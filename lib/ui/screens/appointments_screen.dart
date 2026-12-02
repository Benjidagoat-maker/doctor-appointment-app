import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../controllers/patient_controller.dart';
import '../../models/models.dart';
import '../components/liquid_glass.dart';
import '../theme/doctor_care_theme.dart';

class AppointmentsScreen extends StatefulWidget {
  const AppointmentsScreen({
    super.key,
    required this.controller,
    required this.bottomOverlayPadding,
  });

  final PatientController controller;
  final double bottomOverlayPadding;

  @override
  State<AppointmentsScreen> createState() => _AppointmentsScreenState();
}

class _AppointmentsScreenState extends State<AppointmentsScreen> {
  int _selectedTab = 0;
  static const List<String> _tabTitles = ['Upcoming', 'Past', 'Cancelled'];

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;
    final mediaPadding = MediaQuery.paddingOf(context);
    final dateFormatter = DateFormat('EEE d, HH:mm');

    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final appointmentsState = widget.controller.appointmentsState;
        final allAppointments =
            appointmentsState is UiSuccess<List<AppointmentModel>>
                ? appointmentsState.data
                : const <AppointmentModel>[];
        final now = DateTime.now().millisecondsSinceEpoch;

        final upcoming = allAppointments
            .where(
              (it) =>
                  !it.isCancelled &&
                  !it.isCompleted &&
                  !it.isNoShow &&
                  it.dateMillis > now,
            )
            .toList()
          ..sort((a, b) => a.dateMillis.compareTo(b.dateMillis));

        final past = allAppointments
            .where(
              (it) =>
                  !it.isCancelled &&
                  (it.dateMillis <= now || it.isCompleted || it.isNoShow),
            )
            .toList()
          ..sort((a, b) => b.dateMillis.compareTo(a.dateMillis));

        final cancelled =
            allAppointments.where((it) => it.isCancelled).toList()
              ..sort((a, b) => b.dateMillis.compareTo(a.dateMillis));

        final upcomingCount = upcoming.length;

        return Stack(
          alignment: Alignment.topCenter,
          children: [
            Align(
              alignment: Alignment.topCenter,
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 720),
                child: CustomScrollView(
                  slivers: [
                    SliverPadding(
                      padding: EdgeInsets.only(
                        left: 20,
                        right: 20,
                        top: mediaPadding.top + 88,
                        bottom: mediaPadding.bottom + widget.bottomOverlayPadding,
                      ),
                      sliver: SliverList.list(
                        children: [
                          Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(4),
                            decoration: ShapeDecoration(
                              shape: StadiumBorder(
                                side: BorderSide(color: palette.cardBorder),
                              ),
                              color: palette.segmentTrack,
                            ),
                            child: Row(
                              children: [
                                for (int i = 0; i < _tabTitles.length; i++) ...[
                                  if (i > 0) const SizedBox(width: 4),
                                  Expanded(
                                    child: Material(
                                      key: Key(
                                        'appointments_tab_${_tabTitles[i].toLowerCase()}',
                                      ),
                                      color: Colors.transparent,
                                      child: InkWell(
                                        onTap: () =>
                                            setState(() => _selectedTab = i),
                                        borderRadius:
                                            BorderRadius.circular(999),
                                        child: AnimatedContainer(
                                          duration: const Duration(
                                            milliseconds: 200,
                                          ),
                                          constraints: const BoxConstraints(
                                            minHeight: 48,
                                          ),
                                          decoration: ShapeDecoration(
                                            shape: const StadiumBorder(),
                                            color: _selectedTab == i
                                                ? palette.segmentSelected
                                                : Colors.transparent,
                                          ),
                                          alignment: Alignment.center,
                                          padding: const EdgeInsets.symmetric(
                                            vertical: 10,
                                          ),
                                          child: Text(
                                            _tabTitles[i],
                                            style: textTheme.labelLarge
                                                ?.copyWith(
                                              fontWeight: _selectedTab == i
                                                  ? FontWeight.w600
                                                  : FontWeight.w500,
                                              color: _selectedTab == i
                                                  ? palette.ink
                                                  : palette.muted,
                                            ),
                                          ),
                                        ),
                                      ),
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ),
                          const SizedBox(height: 12),
                          ..._buildAppointmentsContent(
                            context: context,
                            palette: palette,
                            textTheme: textTheme,
                            state: appointmentsState,
                            upcoming: upcoming,
                            past: past,
                            cancelled: cancelled,
                            now: now,
                            dateFormatter: dateFormatter,
                          ),
                        ],
                      ),
                    ),
                  ],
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
                  constraints: const BoxConstraints(maxWidth: 720),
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
                          Expanded(
                            child: Text(
                              'My appointments',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: textTheme.titleLarge?.copyWith(
                                color: palette.ink,
                              ),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 12,
                              vertical: 6,
                            ),
                            decoration: ShapeDecoration(
                              shape: StadiumBorder(
                                side: BorderSide(
                                  color: palette.glassActivePillBorder,
                                ),
                              ),
                              color: palette.glassActivePillBg,
                            ),
                            child: Text(
                              '$upcomingCount upcoming',
                              style: textTheme.labelMedium?.copyWith(
                                color: palette.glassActiveContent,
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
          ],
        );
      },
    );
  }

  List<Widget> _buildAppointmentsContent({
    required BuildContext context,
    required DoctorCarePalette palette,
    required TextTheme textTheme,
    required UiState<List<AppointmentModel>> state,
    required List<AppointmentModel> upcoming,
    required List<AppointmentModel> past,
    required List<AppointmentModel> cancelled,
    required int now,
    required DateFormat dateFormatter,
  }) {
    switch (state) {
      case UiLoading<List<AppointmentModel>>():
        return [
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 72),
            child: Center(
              child: CircularProgressIndicator(color: palette.primary),
            ),
          ),
        ];
      case UiError<List<AppointmentModel>>(:final message):
        return [
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 56, horizontal: 16),
            child: Center(
              child: Text(
                message,
                textAlign: TextAlign.center,
                style: textTheme.bodyLarge?.copyWith(color: palette.danger),
              ),
            ),
          ),
        ];
      case UiSuccess<List<AppointmentModel>>():
        final displayed = switch (_selectedTab) {
          0 => upcoming,
          1 => past,
          _ => cancelled,
        };

        if (displayed.isEmpty) {
          return [
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 56, horizontal: 16),
              child: Column(
                children: [
                  Icon(
                    Icons.event_busy_outlined,
                    size: 48,
                    color: palette.muted.withValues(alpha: 0.7),
                  ),
                  const SizedBox(height: 12),
                  Text(
                    _selectedTab == 0
                        ? 'No upcoming appointments.'
                        : 'No appointments in this section.',
                    textAlign: TextAlign.center,
                    style: textTheme.bodyLarge?.copyWith(color: palette.muted),
                  ),
                ],
              ),
            ),
          ];
        }

        return [
          for (int i = 0; i < displayed.length; i++) ...[
            if (i > 0) const SizedBox(height: 12),
            _AppointmentItemCard(
              appointment: displayed[i],
              formattedDate: dateFormatter.format(
                DateTime.fromMillisecondsSinceEpoch(displayed[i].dateMillis),
              ),
              canCancel: _selectedTab == 0 &&
                  (displayed[i].dateMillis - now) >= 48 * 3600000,
              onCancelClick: () =>
                  _confirmCancelDialog(context, displayed[i]),
            ),
          ],
        ];
    }
  }

  Future<void> _confirmCancelDialog(
    BuildContext context,
    AppointmentModel appt,
  ) async {
    final doctorLabel = appt.doctorName.trim().isNotEmpty
        ? appt.doctorName
        : 'this doctor';

    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        final palette = DoctorCareTheme.paletteOf(dialogContext);
        return AlertDialog(
          title: const Text('Cancel appointment'),
          content: Text(
            'Are you sure you want to cancel your appointment with $doctorLabel?',
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Keep appointment'),
            ),
            FilledButton(
              key: const Key('confirm_cancel_dialog_button'),
              onPressed: () {
                Navigator.of(dialogContext).pop();
                widget.controller.cancelAppointment(appt);
              },
              style: FilledButton.styleFrom(
                backgroundColor: palette.danger,
                foregroundColor: Colors.white,
              ),
              child: const Text('Cancel appointment'),
            ),
          ],
        );
      },
    );
  }
}

class _AppointmentItemCard extends StatelessWidget {
  const _AppointmentItemCard({
    required this.appointment,
    required this.formattedDate,
    required this.canCancel,
    required this.onCancelClick,
  });

  final AppointmentModel appointment;
  final String formattedDate;
  final bool canCancel;
  final VoidCallback onCancelClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;

    final statusLabel = appointment.isCancelled
        ? 'Cancelled'
        : (appointment.isCompleted
            ? 'Completed'
            : (appointment.isNoShow ? 'No-show' : 'Confirmed'));
    final statusBg = appointment.isCancelled ? palette.disabled : palette.tint;
    final statusFg =
        appointment.isCancelled ? palette.muted : palette.glassActiveContent;

    return Container(
      key: Key('appointment_card_${appointment.id}'),
      width: double.infinity,
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: palette.cardSurface,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: palette.cardBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  appointment.doctorName.trim().isNotEmpty
                      ? appointment.doctorName
                      : 'Doctor',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: textTheme.titleMedium?.copyWith(color: palette.ink),
                ),
              ),
              const SizedBox(width: 8),
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 10,
                  vertical: 4,
                ),
                decoration: ShapeDecoration(
                  shape: const StadiumBorder(),
                  color: statusBg,
                ),
                child: Text(
                  statusLabel,
                  style: textTheme.labelMedium?.copyWith(color: statusFg),
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            '${appointment.specialty} · $formattedDate',
            style: textTheme.bodyMedium?.copyWith(color: palette.muted),
          ),
          if (appointment.reason.trim().isNotEmpty) ...[
            const SizedBox(height: 6),
            Text(
              appointment.reason,
              style: textTheme.bodySmall?.copyWith(color: palette.muted),
            ),
          ],
          if (canCancel) ...[
            const SizedBox(height: 12),
            SizedBox(
              width: double.infinity,
              child: OutlinedButton(
                key: Key('cancel_appointment_button_${appointment.id}'),
                onPressed: onCancelClick,
                style: OutlinedButton.styleFrom(
                  foregroundColor: palette.danger,
                  side: BorderSide(color: palette.danger),
                  minimumSize: const Size(0, 48),
                  shape: const StadiumBorder(),
                ),
                child: const Text(
                  'Cancel appointment',
                  style: TextStyle(fontWeight: FontWeight.w600),
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}
