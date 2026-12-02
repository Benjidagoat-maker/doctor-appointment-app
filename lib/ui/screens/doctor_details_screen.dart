import 'dart:async';

import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../controllers/patient_controller.dart';
import '../../models/models.dart';
import '../../utils/slot_generator.dart';
import '../components/doctor_avatar.dart';
import '../components/liquid_glass.dart';
import '../theme/doctor_care_theme.dart';

class DoctorDetailsScreen extends StatefulWidget {
  const DoctorDetailsScreen({
    super.key,
    required this.doctorId,
    required this.controller,
    required this.onBackClick,
  });

  final String doctorId;
  final PatientController controller;
  final VoidCallback onBackClick;

  @override
  State<DoctorDetailsScreen> createState() => _DoctorDetailsScreenState();
}

class _DoctorDetailsScreenState extends State<DoctorDetailsScreen> {
  late final Stream<Set<String>> _bookedSlotsStream;
  StreamSubscription<PatientUiEvent>? _eventsSub;
  final TextEditingController _reasonController = TextEditingController();

  int? _selectedDayMillis;
  int? _selectedSlotMillis;
  String? _initializedForDoctorId;

  @override
  void initState() {
    super.initState();
    _bookedSlotsStream = widget.controller.observeBookedSlots(widget.doctorId);
    _eventsSub = widget.controller.events.listen((event) {
      if (event is PatientBookingSucceededEvent && mounted) {
        widget.onBackClick();
      }
    });
  }

  @override
  void dispose() {
    _eventsSub?.cancel();
    _reasonController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;
    final mediaPadding = MediaQuery.paddingOf(context);

    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final doctorsState = widget.controller.doctorsState;
        final isBooking = widget.controller.isBooking;

        if (doctorsState is UiLoading<List<DoctorModel>>) {
          return Center(
            child: CircularProgressIndicator(color: palette.primary),
          );
        }

        final doctor = doctorsState is UiSuccess<List<DoctorModel>>
            ? doctorsState.data
                .where((d) => d.id == widget.doctorId)
                .firstOrNull
            : null;

        if (doctor == null) {
          return Center(
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    'Doctor profile not found.',
                    style: textTheme.titleMedium?.copyWith(color: palette.ink),
                  ),
                  const SizedBox(height: 12),
                  OutlinedButton(
                    key: const Key('missing_doctor_back_button'),
                    onPressed: widget.onBackClick,
                    child: const Text('Back'),
                  ),
                ],
              ),
            ),
          );
        }

        final now = DateTime.now();
        final todayMidnight = DateTime(now.year, now.month, now.day);
        final todayMidnightMillis = todayMidnight.millisecondsSinceEpoch;

        if (_initializedForDoctorId != doctor.id) {
          _initializedForDoctorId = doctor.id;
          _selectedDayMillis = _findFirstSelectableDay(
            doctor,
            todayMidnightMillis,
          );
          _selectedSlotMillis = null;
        }

        final selectedDayMillis = _selectedDayMillis ?? todayMidnightMillis;
        final availableDates = _buildAvailableDates(doctor, selectedDayMillis);

        final monthDayFormatter = DateFormat('MMM d');
        final dayNameFormatter = DateFormat('E');
        final dayNumFormatter = DateFormat('d');
        final timeFormatter = DateFormat('HH:mm');

        return StreamBuilder<Set<String>>(
          stream: _bookedSlotsStream,
          initialData: const <String>{},
          builder: (context, snapshot) {
            final bookedSlots = snapshot.data ?? const <String>{};
            final slots = SlotGenerator.slotsFor(
              doctor: doctor,
              dayMillis: selectedDayMillis,
              bookedSlotKeys: bookedSlots,
            );

            return Stack(
              alignment: Alignment.topCenter,
              children: [
                Align(
                  alignment: Alignment.topCenter,
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 560),
                    child: SingleChildScrollView(
                      padding: EdgeInsets.only(
                        left: 20,
                        right: 20,
                        top: mediaPadding.top + 88,
                        bottom: mediaPadding.bottom + 104,
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(14),
                            decoration: BoxDecoration(
                              color: palette.cardSurface,
                              borderRadius: BorderRadius.circular(18),
                              border: Border.all(color: palette.cardBorder),
                            ),
                            child: Row(
                              children: [
                                DoctorAvatar(
                                  name: doctor.name,
                                  avatarUrl: doctor.avatarUrl,
                                  size: 56,
                                  containerColor: palette.tint,
                                  contentColor: palette.glassActiveContent,
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        doctor.name,
                                        style: textTheme.titleMedium?.copyWith(
                                          color: palette.ink,
                                        ),
                                      ),
                                      const SizedBox(height: 3),
                                      Text(
                                        doctor.specialty,
                                        style: textTheme.bodyMedium?.copyWith(
                                          color: palette.muted,
                                        ),
                                      ),
                                      if (doctor.clinicAddress
                                          .trim()
                                          .isNotEmpty) ...[
                                        const SizedBox(height: 4),
                                        Text(
                                          doctor.clinicAddress,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: textTheme.bodySmall?.copyWith(
                                            color: palette.muted,
                                          ),
                                        ),
                                      ],
                                    ],
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Container(
                                  width: 10,
                                  height: 10,
                                  decoration: BoxDecoration(
                                    shape: BoxShape.circle,
                                    color: doctor.active
                                        ? palette.success
                                        : palette.muted,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          if (doctor.bio.trim().isNotEmpty) ...[
                            const SizedBox(height: 10),
                            Text(
                              doctor.bio,
                              maxLines: 3,
                              overflow: TextOverflow.ellipsis,
                              style: textTheme.bodyMedium?.copyWith(
                                color: palette.muted,
                              ),
                            ),
                          ],
                          const SizedBox(height: 22),
                          Row(
                            children: [
                              Expanded(
                                child: Text(
                                  'Date',
                                  style: textTheme.titleMedium?.copyWith(
                                    color: palette.ink,
                                  ),
                                ),
                              ),
                              TextButton.icon(
                                key: const Key('open_date_picker_button'),
                                onPressed: availableDates.isEmpty
                                    ? null
                                    : () => _openDatePicker(
                                          context: context,
                                          doctor: doctor,
                                          todayMidnight: todayMidnight,
                                          selectedDayMillis: selectedDayMillis,
                                        ),
                                style: TextButton.styleFrom(
                                  minimumSize: const Size(0, 48),
                                ),
                                icon: Icon(
                                  Icons.calendar_month_outlined,
                                  size: 18,
                                  color: palette.glassActiveContent,
                                ),
                                label: Text(
                                  monthDayFormatter.format(
                                    DateTime.fromMillisecondsSinceEpoch(
                                      selectedDayMillis,
                                    ),
                                  ),
                                  style: TextStyle(
                                    color: palette.glassActiveContent,
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 6),
                          if (availableDates.isEmpty)
                            Text(
                              'No dates available for this doctor.',
                              style: textTheme.bodyMedium?.copyWith(
                                color: palette.muted,
                              ),
                            )
                          else
                            SizedBox(
                              height: 68,
                              child: ListView.separated(
                                scrollDirection: Axis.horizontal,
                                itemCount: availableDates.length,
                                separatorBuilder: (_, _) =>
                                    const SizedBox(width: 8),
                                itemBuilder: (context, index) {
                                  final dateMillis = availableDates[index];
                                  final selected =
                                      dateMillis == selectedDayMillis;
                                  final date =
                                      DateTime.fromMillisecondsSinceEpoch(
                                    dateMillis,
                                  );
                                  return Material(
                                    key: Key('date_chip_$dateMillis'),
                                    color: selected
                                        ? palette.primary
                                        : palette.cardSurface,
                                    shape: RoundedRectangleBorder(
                                      borderRadius: BorderRadius.circular(14),
                                      side: BorderSide(
                                        color: selected
                                            ? palette.primary
                                            : palette.cardBorder,
                                      ),
                                    ),
                                    clipBehavior: Clip.antiAlias,
                                    child: InkWell(
                                      onTap: () {
                                        setState(() {
                                          _selectedDayMillis = dateMillis;
                                          _selectedSlotMillis = null;
                                        });
                                      },
                                      child: SizedBox(
                                        width: 52,
                                        child: Column(
                                          mainAxisAlignment:
                                              MainAxisAlignment.center,
                                          children: [
                                            Text(
                                              dayNameFormatter.format(date),
                                              style: textTheme.labelSmall
                                                  ?.copyWith(
                                                color: selected
                                                    ? Colors.white
                                                    : palette.muted,
                                              ),
                                            ),
                                            const SizedBox(height: 2),
                                            Text(
                                              dayNumFormatter.format(date),
                                              style: textTheme.titleMedium
                                                  ?.copyWith(
                                                color: selected
                                                    ? Colors.white
                                                    : palette.ink,
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                    ),
                                  );
                                },
                              ),
                            ),
                          const SizedBox(height: 22),
                          Text(
                            'Time',
                            style: textTheme.titleMedium?.copyWith(
                              color: palette.ink,
                            ),
                          ),
                          const SizedBox(height: 10),
                          if (slots.isEmpty)
                            Container(
                              width: double.infinity,
                              padding: const EdgeInsets.all(16),
                              decoration: BoxDecoration(
                                color: palette.cardSurface,
                                borderRadius: BorderRadius.circular(14),
                                border: Border.all(color: palette.cardBorder),
                              ),
                              child: Text(
                                'No available times for this date.',
                                textAlign: TextAlign.center,
                                style: textTheme.bodyMedium?.copyWith(
                                  color: palette.muted,
                                ),
                              ),
                            )
                          else
                            _SlotGrid(
                              slots: slots,
                              selectedSlotMillis: _selectedSlotMillis,
                              timeFormatter: timeFormatter,
                              onSlotSelected: (slot) {
                                setState(() {
                                  _selectedSlotMillis = slot;
                                });
                              },
                            ),
                          const SizedBox(height: 18),
                          Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(12),
                            decoration: BoxDecoration(
                              color: palette.tint,
                              borderRadius: BorderRadius.circular(14),
                              border: Border.all(
                                color: palette.glassActivePillBorder,
                              ),
                            ),
                            child: Text(
                              'Instantly confirmed. Free cancellation up to 48 hours before.',
                              style: textTheme.bodyMedium?.copyWith(
                                color: palette.bannerInk,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),

                // Floating pill liquid-glass top header
                Positioned(
                  top: 0,
                  left: 0,
                  right: 0,
                  child: Align(
                    alignment: Alignment.topCenter,
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 560),
                      child: Padding(
                        padding: EdgeInsets.only(
                          top: mediaPadding.top + 10,
                          left: 16,
                          right: 16,
                          bottom: 10,
                        ),
                        child: LiquidGlassTopHeader(
                          child: Row(
                            children: [
                              Container(
                                decoration: ShapeDecoration(
                                  shape: CircleBorder(
                                    side: BorderSide(
                                      color: palette.glassActivePillBorder,
                                    ),
                                  ),
                                  color: palette.glassActivePillBg,
                                ),
                                child: IconButton(
                                  key: const Key('back_button'),
                                  tooltip: 'Back',
                                  onPressed: widget.onBackClick,
                                  icon: Icon(
                                    Icons.arrow_back_rounded,
                                    color: palette.ink,
                                  ),
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Text(
                                  'Book appointment',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: textTheme.titleLarge?.copyWith(
                                    color: palette.ink,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),
                ),

                // Floating pill liquid-glass bottom CTA bar
                Positioned(
                  bottom: 0,
                  left: 0,
                  right: 0,
                  child: Align(
                    alignment: Alignment.bottomCenter,
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 560),
                      child: Padding(
                        padding: EdgeInsets.only(
                          left: 16,
                          right: 16,
                          top: 12,
                          bottom: mediaPadding.bottom + 12,
                        ),
                        child: LiquidGlassSurface(
                          borderRadius: 999,
                          child: Padding(
                            padding: const EdgeInsets.all(8),
                            child: SizedBox(
                              width: double.infinity,
                              height: 52,
                              child: FilledButton(
                                key: const Key('confirm_appointment_button'),
                                onPressed: doctor.active &&
                                        _selectedSlotMillis != null &&
                                        !isBooking
                                    ? () => _showConfirmDialog(
                                          context: context,
                                          doctor: doctor,
                                          slotMillis: _selectedSlotMillis!,
                                        )
                                    : null,
                                style: FilledButton.styleFrom(
                                  backgroundColor: palette.primary,
                                  foregroundColor: Colors.white,
                                  disabledBackgroundColor: palette.disabled,
                                  disabledForegroundColor: palette.muted,
                                  shape: const StadiumBorder(),
                                ),
                                child: isBooking
                                    ? const SizedBox(
                                        width: 20,
                                        height: 20,
                                        child: CircularProgressIndicator(
                                          strokeWidth: 2,
                                          color: Colors.white,
                                        ),
                                      )
                                    : Text(
                                        doctor.active
                                            ? 'Confirm appointment'
                                            : 'Unavailable right now',
                                        style: const TextStyle(
                                          fontWeight: FontWeight.w600,
                                        ),
                                      ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            );
          },
        );
      },
    );
  }

  Future<void> _openDatePicker({
    required BuildContext context,
    required DoctorModel doctor,
    required DateTime todayMidnight,
    required int selectedDayMillis,
  }) async {
    final lastDate = todayMidnight.add(const Duration(days: 60));
    var initialDate = DateTime.fromMillisecondsSinceEpoch(selectedDayMillis);
    initialDate = DateTime(initialDate.year, initialDate.month, initialDate.day);
    if (initialDate.isBefore(todayMidnight)) initialDate = todayMidnight;
    if (initialDate.isAfter(lastDate)) initialDate = lastDate;
    if (!SlotGenerator.isSelectableDay(
      doctor,
      initialDate.millisecondsSinceEpoch,
    )) {
      initialDate = DateTime.fromMillisecondsSinceEpoch(
        _findFirstSelectableDay(doctor, todayMidnight.millisecondsSinceEpoch),
      );
    }

    final picked = await showDatePicker(
      context: context,
      initialDate: initialDate,
      firstDate: todayMidnight,
      lastDate: lastDate,
      selectableDayPredicate: (day) {
        return SlotGenerator.isSelectableDay(doctor, day.millisecondsSinceEpoch);
      },
    );
    if (picked != null && mounted) {
      setState(() {
        _selectedDayMillis =
            DateTime(picked.year, picked.month, picked.day)
                .millisecondsSinceEpoch;
        _selectedSlotMillis = null;
      });
    }
  }

  Future<void> _showConfirmDialog({
    required BuildContext context,
    required DoctorModel doctor,
    required int slotMillis,
  }) async {
    final fullDateTimeFormatter = DateFormat("EEE, MMM d 'at' HH:mm");
    final formattedSlot = fullDateTimeFormatter.format(
      DateTime.fromMillisecondsSinceEpoch(slotMillis),
    );

    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        final palette = DoctorCareTheme.paletteOf(dialogContext);
        return AlertDialog(
          title: const Text('Confirm appointment'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Doctor: ${doctor.name}'),
                const SizedBox(height: 6),
                Text('Specialty: ${doctor.specialty}'),
                if (doctor.clinicAddress.trim().isNotEmpty) ...[
                  const SizedBox(height: 6),
                  Text('Address: ${doctor.clinicAddress}'),
                ],
                const SizedBox(height: 10),
                Text(
                  'Date & time: $formattedSlot',
                  style: TextStyle(
                    fontWeight: FontWeight.w700,
                    color: palette.ink,
                  ),
                ),
                const SizedBox(height: 12),
                TextField(
                  key: const Key('booking_reason_input'),
                  controller: _reasonController,
                  maxLines: 2,
                  style: TextStyle(color: palette.ink),
                  decoration: const InputDecoration(
                    labelText: 'Reason for visit (optional)',
                  ),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Back'),
            ),
            FilledButton(
              key: const Key('dialog_confirm_booking_button'),
              onPressed: () {
                Navigator.of(dialogContext).pop();
                widget.controller.bookAppointment(
                  doctor: doctor,
                  slotMillis: slotMillis,
                  reason: _reasonController.text,
                );
              },
              style: FilledButton.styleFrom(
                backgroundColor: palette.primary,
                foregroundColor: Colors.white,
              ),
              child: const Text('Confirm'),
            ),
          ],
        );
      },
    );
  }
}

class _SlotGrid extends StatelessWidget {
  const _SlotGrid({
    required this.slots,
    required this.selectedSlotMillis,
    required this.timeFormatter,
    required this.onSlotSelected,
  });

  final List<int> slots;
  final int? selectedSlotMillis;
  final DateFormat timeFormatter;
  final ValueChanged<int> onSlotSelected;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final rows = <List<int>>[];
    for (int i = 0; i < slots.length; i += 3) {
      rows.add(
        slots.sublist(i, (i + 3 > slots.length) ? slots.length : i + 3),
      );
    }

    return Column(
      children: [
        for (int r = 0; r < rows.length; r++) ...[
          if (r > 0) const SizedBox(height: 10),
          Row(
            children: [
              for (int c = 0; c < 3; c++) ...[
                if (c > 0) const SizedBox(width: 10),
                if (c < rows[r].length)
                  Expanded(
                    child: OutlinedButton(
                      key: Key('time_slot_${rows[r][c]}'),
                      onPressed: () => onSlotSelected(rows[r][c]),
                      style: OutlinedButton.styleFrom(
                        backgroundColor: selectedSlotMillis == rows[r][c]
                            ? palette.primary
                            : palette.cardSurface,
                        foregroundColor: selectedSlotMillis == rows[r][c]
                            ? Colors.white
                            : palette.ink,
                        side: BorderSide(
                          color: selectedSlotMillis == rows[r][c]
                              ? palette.primary
                              : palette.cardBorder,
                        ),
                        minimumSize: const Size(0, 48),
                        padding: const EdgeInsets.symmetric(vertical: 10),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                      child: Text(
                        timeFormatter.format(
                          DateTime.fromMillisecondsSinceEpoch(rows[r][c]),
                        ),
                        style: const TextStyle(fontWeight: FontWeight.w600),
                      ),
                    ),
                  )
                else
                  const Expanded(child: SizedBox.shrink()),
              ],
            ],
          ),
        ],
      ],
    );
  }
}

int _findFirstSelectableDay(DoctorModel doctor, int todayMidnightMillis) {
  var day = DateTime.fromMillisecondsSinceEpoch(todayMidnightMillis);
  for (int offset = 0; offset <= 60; offset++) {
    final candidate = day.millisecondsSinceEpoch;
    if (SlotGenerator.isSelectableDay(doctor, candidate)) {
      return candidate;
    }
    day = DateTime(day.year, day.month, day.day + 1);
  }
  return todayMidnightMillis;
}

List<int> _buildAvailableDates(DoctorModel doctor, int startMidnightMillis) {
  final result = <int>[];
  var day = DateTime.fromMillisecondsSinceEpoch(startMidnightMillis);
  for (int offset = 0; offset <= 60; offset++) {
    if (result.length >= 7) break;
    final candidate = day.millisecondsSinceEpoch;
    if (SlotGenerator.isSelectableDay(doctor, candidate)) {
      result.add(candidate);
    }
    day = DateTime(day.year, day.month, day.day + 1);
  }
  return result;
}
