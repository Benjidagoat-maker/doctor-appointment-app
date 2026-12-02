import 'dart:async';

import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../controllers/admin_controller.dart';
import '../../models/models.dart';
import '../components/doctor_avatar.dart';
import '../components/liquid_glass.dart';
import '../theme/doctor_care_theme.dart';
import 'admin_dialogs.dart';

class AdminDashboardScreen extends StatefulWidget {
  const AdminDashboardScreen({
    super.key,
    required this.currentUser,
    required this.onSignOutClick,
  });

  final UserModel currentUser;
  final VoidCallback onSignOutClick;

  @override
  State<AdminDashboardScreen> createState() => _AdminDashboardScreenState();
}

class _AdminDashboardScreenState extends State<AdminDashboardScreen> {
  late final AdminController _controller;
  StreamSubscription<AdminUiMessage>? _eventsSub;

  int _selectedTab = 0;
  String? _toastMessage;
  bool _toastIsError = false;
  Timer? _toastTimer;

  @override
  void initState() {
    super.initState();
    _controller = AdminController(currentUserId: widget.currentUser.uid);
    _eventsSub = _controller.events.listen((event) {
      if (mounted) {
        _showToast(event.message, isError: event.isError);
      }
    });
  }

  void _showToast(String message, {required bool isError}) {
    _toastTimer?.cancel();
    setState(() {
      _toastMessage = message;
      _toastIsError = isError;
    });
    _toastTimer = Timer(const Duration(seconds: 3), () {
      if (mounted) {
        setState(() => _toastMessage = null);
      }
    });
  }

  @override
  void dispose() {
    _toastTimer?.cancel();
    _eventsSub?.cancel();
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);

    return ListenableBuilder(
      listenable: _controller,
      builder: (context, _) {
        final usersState = _controller.usersState;
        final doctorsState = _controller.doctorsState;
        final appointmentsState = _controller.appointmentsState;

        final users = usersState is UiSuccess<List<UserModel>>
            ? usersState.data
            : const <UserModel>[];
        final doctors = doctorsState is UiSuccess<List<DoctorModel>>
            ? doctorsState.data
            : const <DoctorModel>[];
        final appointments =
            appointmentsState is UiSuccess<List<AppointmentModel>>
                ? appointmentsState.data
                : const <AppointmentModel>[];

        final fabLabel = switch (_selectedTab) {
          0 => widget.currentUser.isSupervisor ? 'Add Admin' : null,
          1 => 'Add Doctor',
          _ => 'New Appt',
        };

        return DoctorCareBackdrop(
          isAdminTheme: true,
          child: Scaffold(
            backgroundColor: Colors.transparent,
            floatingActionButton: fabLabel == null
                ? null
                : FloatingActionButton.extended(
                    key: const Key('admin_fab'),
                    onPressed: () {
                      if (_selectedTab == 0) {
                        showAddAdminDialog(
                          context: context,
                          registeredUsers: users,
                          isSubmitting: () => _controller.isSubmitting,
                          onSubmitEmail: _controller.grantAdminByEmail,
                        );
                      } else if (_selectedTab == 1) {
                        showAddDoctorDialog(
                          context: context,
                          isSubmitting: () => _controller.isSubmitting,
                          onSubmit: _controller.addDoctor,
                        );
                      } else {
                        if (doctors.isEmpty) {
                          _controller.showInfoToast(
                            'No doctors registered yet. Add a doctor first.',
                          );
                        } else {
                          showCreateAdminAppointmentDialog(
                            context: context,
                            doctors: doctors,
                            isSubmitting: () => _controller.isSubmitting,
                            onSubmit: _controller.createAdminAppointment,
                          );
                        }
                      }
                    },
                    shape: const StadiumBorder(),
                    backgroundColor: palette.primary,
                    foregroundColor: Colors.white,
                    icon: const Icon(Icons.add_rounded),
                    label: Text(
                      fabLabel,
                      style: const TextStyle(fontWeight: FontWeight.w700),
                    ),
                  ),
            body: SafeArea(
              child: Stack(
                children: [
                  Align(
                    alignment: Alignment.topCenter,
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 960),
                      child: Column(
                        children: [
                          _AdminTopHeader(
                            email: widget.currentUser.email,
                            isSupervisor: widget.currentUser.isSupervisor,
                            onSignOutClick: widget.onSignOutClick,
                          ),
                          _AdminMetricsSummary(
                            totalUsers: users.length,
                            onlineUsers: users.where((u) => u.online).length,
                            activeDoctors:
                                doctors.where((d) => d.active).length,
                            totalDoctors: doctors.length,
                            totalAppointments: appointments.length,
                          ),
                          _AdminTabsBar(
                            selectedTab: _selectedTab,
                            onTabSelected: (idx) =>
                                setState(() => _selectedTab = idx),
                          ),
                          Expanded(
                            child: switch (_selectedTab) {
                              0 => _AdminUsersTab(
                                  state: usersState,
                                  isSupervisor:
                                      widget.currentUser.isSupervisor,
                                  onGrantAdmin: _controller.grantAdmin,
                                  onRevokeAdminClick: (user) =>
                                      showRevokeAdminConfirmDialog(
                                    context: context,
                                    user: user,
                                    onConfirm: () =>
                                        _controller.revokeAdmin(user),
                                  ),
                                ),
                              1 => _AdminDoctorsTab(
                                  state: doctorsState,
                                  selectedSpecialty:
                                      _controller.selectedSpecialty,
                                  onSelectSpecialty:
                                      _controller.selectSpecialty,
                                  onToggleAvailability:
                                      _controller.setDoctorAvailability,
                                  onDeleteDoctorClick: (doc) =>
                                      showDeleteDoctorConfirmDialog(
                                    context: context,
                                    doctor: doc,
                                    onConfirm: () =>
                                        _controller.deleteDoctor(doc),
                                  ),
                                  onAddDoctorClick: () => showAddDoctorDialog(
                                    context: context,
                                    isSubmitting: () =>
                                        _controller.isSubmitting,
                                    onSubmit: _controller.addDoctor,
                                  ),
                                ),
                              _ => _AdminAppointmentsTab(
                                  state: appointmentsState,
                                  selectedStatus:
                                      _controller.selectedApptStatus,
                                  onSelectStatus:
                                      _controller.selectAppointmentStatus,
                                  onUpdateStatus:
                                      _controller.updateAppointmentStatus,
                                  onRescheduleClick: (appt) =>
                                      showRescheduleAppointmentFlow(
                                    context: context,
                                    appointment: appt,
                                    onRescheduleConfirmed: (newMillis) =>
                                        _controller.rescheduleAppointment(
                                      appt,
                                      newMillis,
                                    ),
                                  ),
                                  onDeleteClick: (appt) =>
                                      showDeleteAppointmentConfirmDialog(
                                    context: context,
                                    appointment: appt,
                                    onConfirm: () =>
                                        _controller.deleteAppointment(appt),
                                  ),
                                ),
                            },
                          ),
                        ],
                      ),
                    ),
                  ),
                  if (_toastMessage != null)
                    Positioned(
                      left: 16,
                      right: 16,
                      bottom: 16,
                      child: Center(
                        child: ConstrainedBox(
                          constraints: const BoxConstraints(maxWidth: 520),
                          child: Material(
                            color: _toastIsError
                                ? palette.danger
                                : palette.primary,
                            elevation: 6,
                            borderRadius: BorderRadius.circular(14),
                            child: Padding(
                              padding: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                              child: Text(
                                _toastMessage!,
                                style: const TextStyle(
                                  color: Colors.white,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }
}

class _AdminTopHeader extends StatelessWidget {
  const _AdminTopHeader({
    required this.email,
    required this.isSupervisor,
    required this.onSignOutClick,
  });

  final String email;
  final bool isSupervisor;
  final VoidCallback onSignOutClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      child: LiquidGlassTopHeader(
        child: Row(
          children: [
            Container(
              width: 40,
              height: 40,
              decoration: const BoxDecoration(
                shape: BoxShape.circle,
                gradient: DoctorCareColors.adminGreenGradient,
              ),
              alignment: Alignment.center,
              child: const Icon(
                Icons.admin_panel_settings_rounded,
                color: Colors.white,
                size: 22,
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Row(
                    children: [
                      Flexible(
                        child: Text(
                          'Doctor Care',
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: textTheme.titleMedium?.copyWith(
                            fontWeight: FontWeight.w800,
                            color: palette.adminInk,
                          ),
                        ),
                      ),
                      const SizedBox(width: 6),
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 2,
                        ),
                        decoration: ShapeDecoration(
                          shape: StadiumBorder(
                            side: BorderSide(
                              color: palette.adminAccent.withValues(alpha: 0.35),
                            ),
                          ),
                          color: palette.adminAccent.withValues(alpha: 0.14),
                        ),
                        child: Text(
                          isSupervisor ? 'SUPERVISOR' : 'ADMIN',
                          style: TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                            color: palette.adminAccent,
                          ),
                        ),
                      ),
                    ],
                  ),
                  if (email.trim().isNotEmpty)
                    Text(
                      email,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: textTheme.bodySmall?.copyWith(
                        color: palette.adminMuted,
                      ),
                    ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            Container(
              decoration: ShapeDecoration(
                shape: CircleBorder(
                  side: BorderSide(
                    color: palette.danger.withValues(alpha: 0.28),
                  ),
                ),
                color: palette.danger.withValues(alpha: 0.10),
              ),
              child: IconButton(
                key: const Key('admin_sign_out_button'),
                tooltip: 'Sign out',
                onPressed: onSignOutClick,
                icon: Icon(Icons.logout_rounded, color: palette.danger),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _AdminMetricsSummary extends StatelessWidget {
  const _AdminMetricsSummary({
    required this.totalUsers,
    required this.onlineUsers,
    required this.activeDoctors,
    required this.totalDoctors,
    required this.totalAppointments,
  });

  final int totalUsers;
  final int onlineUsers;
  final int activeDoctors;
  final int totalDoctors;
  final int totalAppointments;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 6),
      child: Row(
        children: [
          Expanded(
            child: _MetricTile(
              label: 'Total Users',
              value: '$totalUsers',
              icon: Icons.people_alt_rounded,
              accentColor: palette.adminAccent,
            ),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: _MetricTile(
              label: 'Online Live',
              value: '$onlineUsers',
              icon: Icons.bolt_rounded,
              accentColor: palette.success,
              showPulseDot: true,
            ),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: _MetricTile(
              label: 'Doctors',
              value: '$activeDoctors/$totalDoctors',
              icon: Icons.medical_services_rounded,
              accentColor: const Color(0xFF34D399),
            ),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: _MetricTile(
              label: 'Appts',
              value: '$totalAppointments',
              icon: Icons.event_available_rounded,
              accentColor: const Color(0xFF6EE7B7),
            ),
          ),
        ],
      ),
    );
  }
}

class _MetricTile extends StatelessWidget {
  const _MetricTile({
    required this.label,
    required this.value,
    required this.icon,
    required this.accentColor,
    this.showPulseDot = false,
  });

  final String label;
  final String value;
  final IconData icon;
  final Color accentColor;
  final bool showPulseDot;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 12),
      decoration: BoxDecoration(
        color: palette.adminCardSurface,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: palette.adminGlassBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(icon, size: 16, color: accentColor),
              if (showPulseDot) ...[
                const SizedBox(width: 4),
                Container(
                  width: 7,
                  height: 7,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: palette.success,
                  ),
                ),
              ],
            ],
          ),
          const SizedBox(height: 6),
          Text(
            value,
            style: TextStyle(
              fontSize: 16,
              fontWeight: FontWeight.w800,
              color: palette.adminInk,
              fontFamily: DoctorCareTheme.displayFontFamily,
            ),
          ),
          Text(
            label,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              fontSize: 10,
              color: palette.adminMuted,
            ),
          ),
        ],
      ),
    );
  }
}

class _AdminTabsBar extends StatelessWidget {
  const _AdminTabsBar({
    required this.selectedTab,
    required this.onTabSelected,
  });

  final int selectedTab;
  final ValueChanged<int> onTabSelected;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    const tabs = [
      ('Users', Icons.people_outline, 'admin_tab_users'),
      ('Doctors', Icons.medical_services_outlined, 'admin_tab_doctors'),
      ('Appointments', Icons.calendar_month_outlined, 'admin_tab_appointments'),
    ];

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      child: LiquidGlassSurface(
        borderRadius: 999,
        shadowElevation: 10,
        child: Padding(
          padding: const EdgeInsets.all(5),
          child: Row(
            children: [
              for (int i = 0; i < tabs.length; i++) ...[
                if (i > 0) const SizedBox(width: 4),
                Expanded(
                  child: Material(
                    key: Key(tabs[i].$3),
                    color: Colors.transparent,
                    child: InkWell(
                      onTap: () => onTabSelected(i),
                      borderRadius: BorderRadius.circular(999),
                      child: Container(
                        constraints: const BoxConstraints(minHeight: 48),
                        decoration: selectedTab == i
                            ? const ShapeDecoration(
                                shape: StadiumBorder(),
                                gradient: DoctorCareColors.adminGreenGradient,
                              )
                            : const ShapeDecoration(
                                shape: StadiumBorder(),
                                color: Colors.transparent,
                              ),
                        padding: const EdgeInsets.symmetric(
                          horizontal: 6,
                          vertical: 8,
                        ),
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Icon(
                              tabs[i].$2,
                              size: 16,
                              color: selectedTab == i
                                  ? Colors.white
                                  : palette.adminInk,
                            ),
                            const SizedBox(width: 5),
                            Flexible(
                              child: Text(
                                tabs[i].$1,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(
                                  fontSize: 12,
                                  fontWeight: selectedTab == i
                                      ? FontWeight.w700
                                      : FontWeight.w500,
                                  color: selectedTab == i
                                      ? Colors.white
                                      : palette.adminInk,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

class _AdminUsersTab extends StatelessWidget {
  const _AdminUsersTab({
    required this.state,
    required this.isSupervisor,
    required this.onGrantAdmin,
    required this.onRevokeAdminClick,
  });

  final UiState<List<UserModel>> state;
  final bool isSupervisor;
  final ValueChanged<UserModel> onGrantAdmin;
  final ValueChanged<UserModel> onRevokeAdminClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    switch (state) {
      case UiLoading<List<UserModel>>():
        return _AdminCenterLoader(color: palette.primary);
      case UiError<List<UserModel>>(:final message):
        return _AdminCenterError(message: message, color: palette.danger);
      case UiSuccess<List<UserModel>>(:final data):
        if (data.isEmpty) {
          return _AdminCenterEmpty(
            icon: Icons.people_outline,
            message: 'No registered users found.',
            color: palette.adminMuted,
          );
        }
        final dateFormat = DateFormat('M/d/yy HH:mm');
        return ListView.separated(
          padding: EdgeInsets.fromLTRB(
            16,
            6,
            16,
            isSupervisor ? 96 : 32,
          ),
          itemCount: data.length,
          separatorBuilder: (_, _) => const SizedBox(height: 10),
          itemBuilder: (context, index) {
            final user = data[index];
            final displayName = user.name.trim().isNotEmpty
                ? user.name
                : (user.email.trim().isNotEmpty ? user.email : 'User');
            final initial = displayName[0].toUpperCase();
            final isElevated = user.isSupervisor || user.isAdmin;
            final badgeLabel = user.isSupervisor
                ? 'SUPERVISOR'
                : (user.isAdmin ? 'ADMIN' : 'USER');

            final presenceLabel = user.online
                ? 'Online Now'
                : (user.lastLogin != null
                    ? 'Last seen: ${dateFormat.format(user.lastLogin!)}'
                    : 'Offline');

            return Container(
              key: Key('admin_user_card_${user.uid}'),
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
              decoration: BoxDecoration(
                color: palette.adminCardSurface,
                borderRadius: BorderRadius.circular(18),
                border: Border.all(
                  width: 1.2,
                  color: isElevated
                      ? palette.adminAccent.withValues(alpha: 0.45)
                      : palette.adminGlassBorder,
                ),
              ),
              child: Row(
                children: [
                  SizedBox(
                    width: 44,
                    height: 44,
                    child: Stack(
                      children: [
                        Container(
                          width: 44,
                          height: 44,
                          decoration: BoxDecoration(
                            shape: BoxShape.circle,
                            color:
                                isElevated ? palette.primary : palette.disabled,
                          ),
                          alignment: Alignment.center,
                          child: Text(
                            initial,
                            style: TextStyle(
                              color:
                                  isElevated ? Colors.white : palette.adminInk,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ),
                        Positioned(
                          right: 0,
                          bottom: 0,
                          child: Container(
                            width: 12,
                            height: 12,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: user.online
                                  ? palette.success
                                  : palette.adminMuted.withValues(alpha: 0.6),
                              border: Border.all(
                                color: palette.background,
                                width: 2,
                              ),
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Flexible(
                              child: Text(
                                displayName,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(
                                  fontWeight: FontWeight.w700,
                                  fontSize: 15,
                                  color: palette.adminInk,
                                ),
                              ),
                            ),
                            const SizedBox(width: 6),
                            Container(
                              padding: const EdgeInsets.symmetric(
                                horizontal: 8,
                                vertical: 2,
                              ),
                              decoration: ShapeDecoration(
                                shape: StadiumBorder(
                                  side: BorderSide(
                                    color: isElevated
                                        ? palette.adminAccent
                                            .withValues(alpha: 0.38)
                                        : palette.adminGlassBorder,
                                  ),
                                ),
                                color: isElevated
                                    ? palette.adminAccent
                                        .withValues(alpha: 0.16)
                                    : palette.disabled,
                              ),
                              child: Text(
                                badgeLabel,
                                style: TextStyle(
                                  fontSize: 10,
                                  fontWeight: FontWeight.w800,
                                  color: isElevated
                                      ? palette.adminAccent
                                      : palette.adminMuted,
                                ),
                              ),
                            ),
                          ],
                        ),
                        Text(
                          user.email,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(
                            fontSize: 12,
                            color: palette.adminMuted,
                          ),
                        ),
                        const SizedBox(height: 3),
                        Row(
                          children: [
                            Icon(
                              user.online
                                  ? Icons.circle
                                  : Icons.history_outlined,
                              size: 11,
                              color: user.online
                                  ? palette.success
                                  : palette.adminMuted,
                            ),
                            const SizedBox(width: 4),
                            Text(
                              presenceLabel,
                              style: TextStyle(
                                fontSize: 11,
                                fontWeight: user.online
                                    ? FontWeight.w700
                                    : FontWeight.w400,
                                color: user.online
                                    ? palette.success
                                    : palette.adminMuted,
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                  if (isSupervisor && !user.isSupervisor) ...[
                    const SizedBox(width: 8),
                    if (user.isAdmin)
                      OutlinedButton(
                        key: Key('revoke_admin_button_${user.uid}'),
                        onPressed: () => onRevokeAdminClick(user),
                        style: OutlinedButton.styleFrom(
                          foregroundColor: palette.danger,
                          side: BorderSide(
                            color: palette.danger.withValues(alpha: 0.45),
                          ),
                          minimumSize: const Size(0, 48),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 12,
                            vertical: 8,
                          ),
                          shape: const StadiumBorder(),
                        ),
                        child: const Text(
                          'Revoke',
                          style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      )
                    else
                      FilledButton(
                        key: Key('promote_admin_button_${user.uid}'),
                        onPressed: () => onGrantAdmin(user),
                        style: FilledButton.styleFrom(
                          backgroundColor: palette.primary,
                          foregroundColor: Colors.white,
                          minimumSize: const Size(0, 48),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 12,
                            vertical: 8,
                          ),
                          shape: const StadiumBorder(),
                        ),
                        child: const Text(
                          'Make Admin',
                          style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ),
                  ],
                ],
              ),
            );
          },
        );
    }
  }
}

class _AdminDoctorsTab extends StatelessWidget {
  const _AdminDoctorsTab({
    required this.state,
    required this.selectedSpecialty,
    required this.onSelectSpecialty,
    required this.onToggleAvailability,
    required this.onDeleteDoctorClick,
    required this.onAddDoctorClick,
  });

  final UiState<List<DoctorModel>> state;
  final String selectedSpecialty;
  final ValueChanged<String> onSelectSpecialty;
  final void Function(DoctorModel, bool) onToggleAvailability;
  final ValueChanged<DoctorModel> onDeleteDoctorClick;
  final VoidCallback onAddDoctorClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;

    return Column(
      children: [
        SizedBox(
          height: 54,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
            itemCount: DoctorModel.specialties.length,
            separatorBuilder: (_, _) => const SizedBox(width: 8),
            itemBuilder: (context, index) {
              final spec = DoctorModel.specialties[index];
              final selected = selectedSpecialty == spec;
              return FilterChip(
                selected: selected,
                showCheckmark: false,
                onSelected: (_) => onSelectSpecialty(spec),
                label: Text(
                  spec,
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
                    color: selected ? Colors.white : palette.adminInk,
                  ),
                ),
                backgroundColor: palette.adminCardSurface,
                selectedColor: palette.primary,
                side: BorderSide(
                  color: selected ? palette.primary : palette.adminGlassBorder,
                ),
                shape: const StadiumBorder(),
              );
            },
          ),
        ),
        Expanded(
          child: switch (state) {
            UiLoading<List<DoctorModel>>() =>
              _AdminCenterLoader(color: palette.primary),
            UiError<List<DoctorModel>>(:final message) =>
              _AdminCenterError(message: message, color: palette.danger),
            UiSuccess<List<DoctorModel>>(:final data) => _buildDoctorsList(
                palette: palette,
                textTheme: textTheme,
                doctors: data,
              ),
          },
        ),
      ],
    );
  }

  Widget _buildDoctorsList({
    required DoctorCarePalette palette,
    required TextTheme textTheme,
    required List<DoctorModel> doctors,
  }) {
    final filtered = selectedSpecialty == 'All'
        ? doctors
        : doctors
            .where(
              (d) => d.specialty.toLowerCase() == selectedSpecialty.toLowerCase(),
            )
            .toList();

    if (filtered.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(
                Icons.medical_information_outlined,
                size: 48,
                color: palette.adminMuted,
              ),
              const SizedBox(height: 10),
              Text(
                'No doctors found in $selectedSpecialty.',
                style: textTheme.bodyLarge?.copyWith(color: palette.adminMuted),
              ),
              const SizedBox(height: 12),
              FilledButton.icon(
                onPressed: onAddDoctorClick,
                style: FilledButton.styleFrom(
                  backgroundColor: palette.primary,
                  foregroundColor: Colors.white,
                  minimumSize: const Size(0, 48),
                  shape: const StadiumBorder(),
                ),
                icon: const Icon(Icons.add_rounded),
                label: const Text('Add Doctor to Category'),
              ),
            ],
          ),
        ),
      );
    }

    return ListView.separated(
      padding: const EdgeInsets.fromLTRB(16, 6, 16, 96),
      itemCount: filtered.length,
      separatorBuilder: (_, _) => const SizedBox(height: 12),
      itemBuilder: (context, index) {
        final doc = filtered[index];
        return Container(
          key: Key('admin_doctor_card_${doc.id}'),
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            color: palette.adminCardSurface,
            borderRadius: BorderRadius.circular(18),
            border: Border.all(
              width: 1.2,
              color: palette.adminGlassBorder,
            ),
          ),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              DoctorAvatar(
                name: doc.name,
                avatarUrl: doc.avatarUrl,
                size: 52,
                containerColor: palette.tint,
                contentColor: palette.adminAccent,
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      doc.name,
                      style: TextStyle(
                        fontWeight: FontWeight.w700,
                        fontSize: 15,
                        color: palette.adminInk,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 10,
                        vertical: 3,
                      ),
                      decoration: ShapeDecoration(
                        shape: const StadiumBorder(),
                        color: palette.adminAccent.withValues(alpha: 0.15),
                      ),
                      child: Text(
                        doc.specialty,
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                          color: palette.adminAccent,
                        ),
                      ),
                    ),
                    if (doc.bio.trim().isNotEmpty) ...[
                      const SizedBox(height: 6),
                      Text(
                        doc.bio,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          fontSize: 12,
                          color: palette.adminMuted,
                        ),
                      ),
                    ],
                    if (doc.phone.trim().isNotEmpty ||
                        doc.experienceYears > 0) ...[
                      const SizedBox(height: 6),
                      Wrap(
                        spacing: 10,
                        runSpacing: 4,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          if (doc.phone.trim().isNotEmpty)
                            Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Icon(
                                  Icons.phone_outlined,
                                  size: 13,
                                  color: palette.adminMuted,
                                ),
                                const SizedBox(width: 4),
                                Text(
                                  doc.phone,
                                  style: TextStyle(
                                    fontSize: 12,
                                    color: palette.adminMuted,
                                  ),
                                ),
                              ],
                            ),
                          if (doc.experienceYears > 0)
                            Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Icon(
                                  Icons.work_history_outlined,
                                  size: 13,
                                  color: palette.adminMuted,
                                ),
                                const SizedBox(width: 4),
                                Text(
                                  '${doc.experienceYears} yrs exp',
                                  style: TextStyle(
                                    fontSize: 12,
                                    color: palette.adminMuted,
                                  ),
                                ),
                              ],
                            ),
                        ],
                      ),
                    ],
                  ],
                ),
              ),
              Column(
                children: [
                  Switch(
                    key: Key('doctor_switch_${doc.id}'),
                    value: doc.active,
                    onChanged: (val) => onToggleAvailability(doc, val),
                    activeThumbColor: Colors.white,
                    activeTrackColor: palette.primary,
                  ),
                  IconButton(
                    key: Key('delete_doctor_button_${doc.id}'),
                    tooltip: 'Delete',
                    onPressed: () => onDeleteDoctorClick(doc),
                    icon: Icon(
                      Icons.delete_outline,
                      color: palette.danger,
                    ),
                  ),
                ],
              ),
            ],
          ),
        );
      },
    );
  }
}

class _AdminAppointmentsTab extends StatelessWidget {
  const _AdminAppointmentsTab({
    required this.state,
    required this.selectedStatus,
    required this.onSelectStatus,
    required this.onUpdateStatus,
    required this.onRescheduleClick,
    required this.onDeleteClick,
  });

  final UiState<List<AppointmentModel>> state;
  final String selectedStatus;
  final ValueChanged<String> onSelectStatus;
  final void Function(AppointmentModel, String) onUpdateStatus;
  final ValueChanged<AppointmentModel> onRescheduleClick;
  final ValueChanged<AppointmentModel> onDeleteClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final dateFormat = DateFormat('EEE, MMM d, HH:mm');

    return Column(
      children: [
        SizedBox(
          height: 54,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
            itemCount: AppointmentModel.adminStatusFilters.length,
            separatorBuilder: (_, _) => const SizedBox(width: 8),
            itemBuilder: (context, index) {
              final status = AppointmentModel.adminStatusFilters[index];
              final selected = selectedStatus == status;
              return FilterChip(
                selected: selected,
                showCheckmark: false,
                onSelected: (_) => onSelectStatus(status),
                label: Text(
                  status.replaceAll('_', ' ').toUpperCase(),
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
                    color: selected ? Colors.white : palette.adminInk,
                  ),
                ),
                backgroundColor: palette.adminCardSurface,
                selectedColor: palette.primary,
                side: BorderSide(
                  color: selected ? palette.primary : palette.adminGlassBorder,
                ),
                shape: const StadiumBorder(),
              );
            },
          ),
        ),
        Expanded(
          child: switch (state) {
            UiLoading<List<AppointmentModel>>() =>
              _AdminCenterLoader(color: palette.primary),
            UiError<List<AppointmentModel>>(:final message) =>
              _AdminCenterError(message: message, color: palette.danger),
            UiSuccess<List<AppointmentModel>>(:final data) =>
              _buildAppointmentsList(
                palette: palette,
                appointments: data,
                dateFormat: dateFormat,
              ),
          },
        ),
      ],
    );
  }

  Widget _buildAppointmentsList({
    required DoctorCarePalette palette,
    required List<AppointmentModel> appointments,
    required DateFormat dateFormat,
  }) {
    final filtered = selectedStatus == 'All'
        ? appointments
        : appointments
            .where(
              (a) =>
                  AppointmentModel.normalizeStatus(a.status) ==
                  AppointmentModel.normalizeStatus(selectedStatus),
            )
            .toList();

    if (filtered.isEmpty) {
      return _AdminCenterEmpty(
        icon: Icons.event_busy_outlined,
        message: 'No appointments found ($selectedStatus).',
        color: palette.adminMuted,
      );
    }

    return ListView.separated(
      padding: const EdgeInsets.fromLTRB(16, 6, 16, 96),
      itemCount: filtered.length,
      separatorBuilder: (_, _) => const SizedBox(height: 12),
      itemBuilder: (context, index) {
        final appt = filtered[index];
        return _AdminAppointmentCard(
          appt: appt,
          formattedDate: dateFormat.format(
            DateTime.fromMillisecondsSinceEpoch(appt.dateMillis),
          ),
          onUpdateStatus: (newStatus) => onUpdateStatus(appt, newStatus),
          onRescheduleClick: () => onRescheduleClick(appt),
          onDeleteClick: () => onDeleteClick(appt),
        );
      },
    );
  }
}

class _AdminAppointmentCard extends StatelessWidget {
  const _AdminAppointmentCard({
    required this.appt,
    required this.formattedDate,
    required this.onUpdateStatus,
    required this.onRescheduleClick,
    required this.onDeleteClick,
  });

  final AppointmentModel appt;
  final String formattedDate;
  final ValueChanged<String> onUpdateStatus;
  final VoidCallback onRescheduleClick;
  final VoidCallback onDeleteClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final patientLabel =
        appt.patientName.trim().isNotEmpty ? appt.patientName : appt.userId;
    final emailSuffix =
        appt.patientEmail.trim().isNotEmpty ? ' (${appt.patientEmail})' : '';

    return Container(
      key: Key('admin_appt_card_${appt.id}'),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: palette.adminCardSurface,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(width: 1.2, color: palette.adminGlassBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 36,
                height: 36,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: appt.isCancelled
                      ? palette.danger.withValues(alpha: 0.14)
                      : palette.adminAccent.withValues(alpha: 0.14),
                ),
                alignment: Alignment.center,
                child: Icon(
                  appt.isCancelled
                      ? Icons.cancel_outlined
                      : Icons.event_available_rounded,
                  size: 20,
                  color: appt.isCancelled ? palette.danger : palette.adminAccent,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      appt.doctorName.trim().isNotEmpty
                          ? appt.doctorName
                          : 'Specialist Doctor',
                      style: TextStyle(
                        fontWeight: FontWeight.w700,
                        fontSize: 15,
                        color: palette.adminInk,
                      ),
                    ),
                    Text(
                      formattedDate,
                      style: TextStyle(
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                        color: palette.adminAccent,
                      ),
                    ),
                  ],
                ),
              ),
              _AdminStatusBadge(status: appt.status),
            ],
          ),
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 10),
            child: Divider(height: 1, color: palette.adminGlassBorder),
          ),
          Row(
            children: [
              Icon(
                Icons.person_pin_outlined,
                size: 14,
                color: palette.adminMuted,
              ),
              const SizedBox(width: 6),
              Expanded(
                child: Text(
                  'Patient: $patientLabel$emailSuffix',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w500,
                    color: palette.adminInk,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              PopupMenuButton<String>(
                key: Key('appt_status_menu_button_${appt.id}'),
                tooltip: 'Change Status',
                onSelected: onUpdateStatus,
                icon: Icon(
                  Icons.edit_note_outlined,
                  color: palette.adminAccent,
                ),
                itemBuilder: (_) => const [
                  PopupMenuItem(value: 'confirmed', child: Text('Confirm')),
                  PopupMenuItem(
                    value: 'completed',
                    child: Text('Mark Completed'),
                  ),
                  PopupMenuItem(
                    value: 'cancelled',
                    child: Text('Cancel Appointment'),
                  ),
                  PopupMenuItem(value: 'no_show', child: Text('Mark No-show')),
                ],
              ),
              IconButton(
                key: Key('appt_reschedule_button_${appt.id}'),
                tooltip: 'Reschedule Date and Time',
                onPressed: onRescheduleClick,
                icon: Icon(
                  Icons.edit_calendar_outlined,
                  color: palette.adminAccent,
                ),
              ),
              IconButton(
                key: Key('appt_delete_button_${appt.id}'),
                tooltip: 'Delete Appointment Record',
                onPressed: onDeleteClick,
                icon: Icon(Icons.delete_outline, color: palette.danger),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _AdminStatusBadge extends StatelessWidget {
  const _AdminStatusBadge({required this.status});
  final String status;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final normalized = AppointmentModel.normalizeStatus(status);
    final (Color bg, Color fg) = switch (normalized) {
      'confirmed' => (
          palette.success.withValues(alpha: 0.16),
          palette.success,
        ),
      'completed' => (
          palette.adminAccent.withValues(alpha: 0.16),
          palette.adminAccent,
        ),
      'no_show' => (
          DoctorCareColors.warningAmberBg,
          DoctorCareColors.warningAmber,
        ),
      _ => (palette.danger.withValues(alpha: 0.16), palette.danger),
    };

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: ShapeDecoration(
        shape: const StadiumBorder(),
        color: bg,
      ),
      child: Text(
        normalized.replaceAll('_', ' ').toUpperCase(),
        style: TextStyle(
          fontSize: 10,
          fontWeight: FontWeight.w800,
          color: fg,
        ),
      ),
    );
  }
}

class _AdminCenterLoader extends StatelessWidget {
  const _AdminCenterLoader({required this.color});
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Center(child: CircularProgressIndicator(color: color));
  }
}

class _AdminCenterError extends StatelessWidget {
  const _AdminCenterError({required this.message, required this.color});
  final String message;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Text(
          message,
          textAlign: TextAlign.center,
          style: TextStyle(color: color),
        ),
      ),
    );
  }
}

class _AdminCenterEmpty extends StatelessWidget {
  const _AdminCenterEmpty({
    required this.icon,
    required this.message,
    required this.color,
  });

  final IconData icon;
  final String message;
  final Color color;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 48, color: color),
            const SizedBox(height: 10),
            Text(
              message,
              textAlign: TextAlign.center,
              style: textTheme.bodyLarge?.copyWith(color: color),
            ),
          ],
        ),
      ),
    );
  }
}
