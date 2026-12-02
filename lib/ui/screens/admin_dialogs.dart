import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart';

import '../../models/models.dart';
import '../theme/doctor_care_theme.dart';

Future<void> showAddDoctorDialog({
  required BuildContext context,
  required bool Function() isSubmitting,
  required Future<String?> Function({
    required String name,
    required String specialty,
    required String phone,
    required int experienceYears,
    required String bio,
    required String avatarUrl,
  }) onSubmit,
}) async {
  final specialtyOptions =
      DoctorModel.specialties.where((s) => s != 'All').toList();
  final nameController = TextEditingController();
  final phoneController = TextEditingController();
  final experienceController = TextEditingController(text: '5');
  final bioController = TextEditingController();
  final avatarController = TextEditingController();
  var selectedSpecialty = specialtyOptions.first;
  var localSubmitting = false;
  String? inlineError;

  try {
    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (context, setState) {
            final palette = DoctorCareTheme.paletteOf(context);
            final busy = localSubmitting || isSubmitting();
            return AlertDialog(
              title: Row(
                children: [
                  Icon(Icons.person_add_rounded, color: palette.adminAccent),
                  const SizedBox(width: 10),
                  const Expanded(child: Text('Add New Doctor')),
                ],
              ),
              content: SizedBox(
                width: 420,
                child: SingleChildScrollView(
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      if (inlineError != null) ...[
                        _DialogErrorBanner(message: inlineError!),
                        const SizedBox(height: 10),
                      ],
                      TextField(
                        key: const Key('add_doctor_name_input'),
                        controller: nameController,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Doctor Name (e.g. Dr. John Doe)',
                          prefixIcon: Icon(Icons.badge_outlined),
                        ),
                      ),
                      const SizedBox(height: 10),
                      DropdownButtonFormField<String>(
                        initialValue: selectedSpecialty,
                        dropdownColor: Theme.of(context).colorScheme.surface,
                        style: TextStyle(color: palette.ink, fontSize: 15),
                        decoration: const InputDecoration(
                          labelText: 'Specialty',
                          prefixIcon: Icon(Icons.local_hospital_outlined),
                        ),
                        items: specialtyOptions
                            .map(
                              (s) => DropdownMenuItem(value: s, child: Text(s)),
                            )
                            .toList(),
                        onChanged: (val) {
                          if (val != null) {
                            setState(() => selectedSpecialty = val);
                          }
                        },
                      ),
                      const SizedBox(height: 10),
                      TextField(
                        key: const Key('add_doctor_phone_input'),
                        controller: phoneController,
                        keyboardType: TextInputType.phone,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Contact / Schedule Phone',
                          prefixIcon: Icon(Icons.phone_outlined),
                        ),
                      ),
                      const SizedBox(height: 10),
                      TextField(
                        controller: experienceController,
                        keyboardType: TextInputType.number,
                        inputFormatters: [
                          FilteringTextInputFormatter.digitsOnly,
                        ],
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Experience (Years)',
                          prefixIcon: Icon(Icons.history_edu_outlined),
                        ),
                      ),
                      const SizedBox(height: 10),
                      TextField(
                        controller: bioController,
                        maxLines: 2,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Bio / Clinical Background',
                          prefixIcon: Icon(Icons.description_outlined),
                        ),
                      ),
                      const SizedBox(height: 10),
                      TextField(
                        controller: avatarController,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Avatar Image URL (Optional)',
                          prefixIcon: Icon(Icons.image_outlined),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(dialogContext).pop(),
                  child: const Text('Cancel'),
                ),
                FilledButton(
                  key: const Key('submit_add_doctor_button'),
                  onPressed: busy
                      ? null
                      : () async {
                          setState(() {
                            localSubmitting = true;
                            inlineError = null;
                          });
                          final err = await onSubmit(
                            name: nameController.text,
                            specialty: selectedSpecialty,
                            phone: phoneController.text,
                            experienceYears:
                                int.tryParse(experienceController.text) ?? 0,
                            bio: bioController.text,
                            avatarUrl: avatarController.text,
                          );
                          if (dialogContext.mounted) {
                            setState(() {
                              localSubmitting = false;
                              inlineError = err;
                            });
                            if (err == null) Navigator.of(dialogContext).pop();
                          }
                        },
                  style: FilledButton.styleFrom(
                    backgroundColor: palette.primary,
                    foregroundColor: Colors.white,
                  ),
                  child: const Text('Add Doctor'),
                ),
              ],
            );
          },
        );
      },
    );
  } finally {
    nameController.dispose();
    phoneController.dispose();
    experienceController.dispose();
    bioController.dispose();
    avatarController.dispose();
  }
}

Future<void> showDeleteDoctorConfirmDialog({
  required BuildContext context,
  required DoctorModel doctor,
  required VoidCallback onConfirm,
}) {
  return showDialog<void>(
    context: context,
    builder: (dialogContext) => AlertDialog(
      title: const Text('Delete Doctor Profile'),
      content: Text(
        'Permanently remove ${doctor.name} (${doctor.specialty}) from the directory?',
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(dialogContext).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(
          key: const Key('confirm_delete_doctor_button'),
          onPressed: () {
            Navigator.of(dialogContext).pop();
            onConfirm();
          },
          style: FilledButton.styleFrom(
            backgroundColor: DoctorCareColors.dangerRed,
            foregroundColor: Colors.white,
          ),
          child: const Text('Delete Doctor'),
        ),
      ],
    ),
  );
}

Future<void> showCreateAdminAppointmentDialog({
  required BuildContext context,
  required List<DoctorModel> doctors,
  required bool Function() isSubmitting,
  required Future<String?> Function({
    required DoctorModel doctor,
    required String patientName,
    required String patientEmail,
    required int slotMillis,
    required String reason,
  }) onSubmit,
}) async {
  final now = DateTime.now();
  final tomorrow = DateTime(now.year, now.month, now.day + 1);
  final dateFormatter = DateFormat('MMM d, yyyy');

  final patientNameController = TextEditingController();
  final patientEmailController = TextEditingController();
  final reasonController = TextEditingController();
  var selectedDoctor = doctors.first;
  var selectedDate = tomorrow;
  var selectedTime = const TimeOfDay(hour: 10, minute: 0);
  var localSubmitting = false;
  String? inlineError;

  try {
    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (context, setState) {
            final palette = DoctorCareTheme.paletteOf(context);
            final textTheme = Theme.of(context).textTheme;
            final busy = localSubmitting || isSubmitting();
            final formattedTime =
                '${selectedTime.hour.toString().padLeft(2, '0')}:${selectedTime.minute.toString().padLeft(2, '0')}';

            return AlertDialog(
              title: Row(
                children: [
                  Icon(Icons.event_note_rounded, color: palette.adminAccent),
                  const SizedBox(width: 10),
                  const Expanded(child: Text('Schedule Appointment')),
                ],
              ),
              content: SizedBox(
                width: 420,
                child: SingleChildScrollView(
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      if (inlineError != null) ...[
                        _DialogErrorBanner(message: inlineError!),
                        const SizedBox(height: 10),
                      ],
                      TextField(
                        key: const Key('admin_appt_patient_name_input'),
                        controller: patientNameController,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Patient Name',
                          prefixIcon: Icon(Icons.person_outline),
                        ),
                      ),
                      const SizedBox(height: 10),
                      TextField(
                        key: const Key('admin_appt_patient_email_input'),
                        controller: patientEmailController,
                        keyboardType: TextInputType.emailAddress,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Patient Email',
                          prefixIcon: Icon(Icons.email_outlined),
                        ),
                      ),
                      const SizedBox(height: 10),
                      DropdownButtonFormField<DoctorModel>(
                        initialValue: selectedDoctor,
                        isExpanded: true,
                        dropdownColor: Theme.of(context).colorScheme.surface,
                        style: TextStyle(color: palette.ink, fontSize: 14),
                        decoration: const InputDecoration(
                          labelText: 'Assigned Doctor & Specialty',
                          prefixIcon: Icon(Icons.medical_services_outlined),
                        ),
                        items: doctors
                            .map(
                              (doc) => DropdownMenuItem(
                                value: doc,
                                child: Text(
                                  '${doc.name} (${doc.specialty})',
                                  overflow: TextOverflow.ellipsis,
                                ),
                              ),
                            )
                            .toList(),
                        onChanged: (doc) {
                          if (doc != null) {
                            setState(() => selectedDoctor = doc);
                          }
                        },
                      ),
                      const SizedBox(height: 10),
                      InkWell(
                        onTap: () async {
                          final picked = await showDatePicker(
                            context: context,
                            initialDate: selectedDate,
                            firstDate: DateTime(now.year, now.month, now.day),
                            lastDate: now.add(const Duration(days: 365)),
                          );
                          if (picked != null) {
                            setState(() => selectedDate = picked);
                          }
                        },
                        borderRadius: BorderRadius.circular(12),
                        child: Container(
                          constraints: const BoxConstraints(minHeight: 48),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 4,
                            vertical: 6,
                          ),
                          child: Row(
                            children: [
                              Icon(
                                Icons.calendar_today_outlined,
                                color: palette.adminAccent,
                              ),
                              const SizedBox(width: 12),
                              Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    dateFormatter.format(selectedDate),
                                    style: TextStyle(
                                      fontWeight: FontWeight.w600,
                                      color: palette.adminInk,
                                    ),
                                  ),
                                  Text(
                                    'Tap to change date',
                                    style: textTheme.bodySmall?.copyWith(
                                      color: palette.adminMuted,
                                    ),
                                  ),
                                ],
                              ),
                            ],
                          ),
                        ),
                      ),
                      InkWell(
                        onTap: () async {
                          final picked = await showTimePicker(
                            context: context,
                            initialTime: selectedTime,
                            builder: (ctx, child) {
                              return MediaQuery(
                                data: MediaQuery.of(ctx).copyWith(
                                  alwaysUse24HourFormat: true,
                                ),
                                child: child!,
                              );
                            },
                          );
                          if (picked != null) {
                            setState(() => selectedTime = picked);
                          }
                        },
                        borderRadius: BorderRadius.circular(12),
                        child: Container(
                          constraints: const BoxConstraints(minHeight: 48),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 4,
                            vertical: 6,
                          ),
                          child: Row(
                            children: [
                              Icon(
                                Icons.access_time_outlined,
                                color: palette.adminAccent,
                              ),
                              const SizedBox(width: 12),
                              Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    formattedTime,
                                    style: TextStyle(
                                      fontWeight: FontWeight.w600,
                                      color: palette.adminInk,
                                    ),
                                  ),
                                  Text(
                                    'Tap to change time slot',
                                    style: textTheme.bodySmall?.copyWith(
                                      color: palette.adminMuted,
                                    ),
                                  ),
                                ],
                              ),
                            ],
                          ),
                        ),
                      ),
                      const SizedBox(height: 8),
                      TextField(
                        controller: reasonController,
                        maxLines: 2,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'Reason for visit (optional)',
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(dialogContext).pop(),
                  child: const Text('Cancel'),
                ),
                FilledButton(
                  key: const Key('submit_admin_appt_button'),
                  onPressed: busy
                      ? null
                      : () async {
                          final slot = DateTime(
                            selectedDate.year,
                            selectedDate.month,
                            selectedDate.day,
                            selectedTime.hour,
                            selectedTime.minute,
                          ).millisecondsSinceEpoch;
                          setState(() {
                            localSubmitting = true;
                            inlineError = null;
                          });
                          final err = await onSubmit(
                            doctor: selectedDoctor,
                            patientName: patientNameController.text,
                            patientEmail: patientEmailController.text,
                            slotMillis: slot,
                            reason: reasonController.text,
                          );
                          if (dialogContext.mounted) {
                            setState(() {
                              localSubmitting = false;
                              inlineError = err;
                            });
                            if (err == null) Navigator.of(dialogContext).pop();
                          }
                        },
                  style: FilledButton.styleFrom(
                    backgroundColor: palette.primary,
                    foregroundColor: Colors.white,
                  ),
                  child: const Text('Book Appointment'),
                ),
              ],
            );
          },
        );
      },
    );
  } finally {
    patientNameController.dispose();
    patientEmailController.dispose();
    reasonController.dispose();
  }
}

Future<void> showRescheduleAppointmentFlow({
  required BuildContext context,
  required AppointmentModel appointment,
  required ValueChanged<int> onRescheduleConfirmed,
}) async {
  final now = DateTime.now();
  final initialDateTime = appointment.dateMillis > now.millisecondsSinceEpoch
      ? DateTime.fromMillisecondsSinceEpoch(appointment.dateMillis)
      : now.add(const Duration(hours: 24));

  final pickedDate = await showDatePicker(
    context: context,
    initialDate: initialDateTime,
    firstDate: DateTime(now.year, now.month, now.day),
    lastDate: now.add(const Duration(days: 365)),
    confirmText: 'Next',
  );
  if (pickedDate == null || !context.mounted) return;

  final pickedTime = await showTimePicker(
    context: context,
    initialTime: TimeOfDay.fromDateTime(initialDateTime),
    helpText: 'Select New Time',
    confirmText: 'Confirm',
    builder: (ctx, child) {
      return MediaQuery(
        data: MediaQuery.of(ctx).copyWith(alwaysUse24HourFormat: true),
        child: child!,
      );
    },
  );
  if (pickedTime == null) return;

  final newMillis = DateTime(
    pickedDate.year,
    pickedDate.month,
    pickedDate.day,
    pickedTime.hour,
    pickedTime.minute,
  ).millisecondsSinceEpoch;

  onRescheduleConfirmed(newMillis);
}

Future<void> showDeleteAppointmentConfirmDialog({
  required BuildContext context,
  required AppointmentModel appointment,
  required VoidCallback onConfirm,
}) {
  final patientLabel = appointment.patientName.trim().isNotEmpty
      ? appointment.patientName
      : appointment.userId;

  return showDialog<void>(
    context: context,
    builder: (dialogContext) => AlertDialog(
      title: const Text('Delete Appointment Record'),
      content: Text(
        'Permanently delete appointment for $patientLabel with ${appointment.doctorName}?',
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(dialogContext).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(
          key: const Key('confirm_delete_appt_button'),
          onPressed: () {
            Navigator.of(dialogContext).pop();
            onConfirm();
          },
          style: FilledButton.styleFrom(
            backgroundColor: DoctorCareColors.dangerRed,
            foregroundColor: Colors.white,
          ),
          child: const Text('Delete Record'),
        ),
      ],
    ),
  );
}

Future<void> showAddAdminDialog({
  required BuildContext context,
  required List<UserModel> registeredUsers,
  required bool Function() isSubmitting,
  required Future<String?> Function(String email) onSubmitEmail,
}) async {
  final emailController = TextEditingController();
  var localSubmitting = false;
  String? inlineError;

  try {
    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (context, setState) {
            final palette = DoctorCareTheme.paletteOf(context);
            final textTheme = Theme.of(context).textTheme;
            final query = emailController.text.trim().toLowerCase();

            final eligibleUsers = registeredUsers
                .where((u) => !u.isAdmin && !u.isSupervisor)
                .where(
                  (u) =>
                      query.isEmpty ||
                      u.email.toLowerCase().contains(query) ||
                      u.name.toLowerCase().contains(query),
                )
                .take(5)
                .toList();

            final busy = localSubmitting || isSubmitting();
            final canSubmit = !busy && emailController.text.trim().contains('@');

            return AlertDialog(
              title: Row(
                children: [
                  Icon(
                    Icons.admin_panel_settings_rounded,
                    color: palette.adminAccent,
                  ),
                  const SizedBox(width: 10),
                  const Expanded(child: Text('Add Admin')),
                ],
              ),
              content: SizedBox(
                width: 420,
                child: SingleChildScrollView(
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      if (inlineError != null) ...[
                        _DialogErrorBanner(message: inlineError!),
                        const SizedBox(height: 10),
                      ],
                      Text(
                        'Only you as supervisor can grant admin access. Enter a registered user\'s email or pick an account below.',
                        style: textTheme.bodySmall?.copyWith(
                          color: palette.adminMuted,
                        ),
                      ),
                      const SizedBox(height: 10),
                      TextField(
                        key: const Key('add_admin_email_input'),
                        controller: emailController,
                        onChanged: (_) => setState(() {}),
                        keyboardType: TextInputType.emailAddress,
                        style: TextStyle(color: palette.ink),
                        decoration: const InputDecoration(
                          labelText: 'User Email',
                          prefixIcon: Icon(Icons.email_outlined),
                        ),
                      ),
                      if (eligibleUsers.isNotEmpty) ...[
                        const SizedBox(height: 12),
                        Text(
                          'Registered Users',
                          style: textTheme.labelMedium?.copyWith(
                            color: palette.adminInk,
                          ),
                        ),
                        const SizedBox(height: 6),
                        for (int i = 0; i < eligibleUsers.length; i++) ...[
                          if (i > 0) const SizedBox(height: 6),
                          Material(
                            color: palette.tint.withValues(alpha: 0.45),
                            borderRadius: BorderRadius.circular(12),
                            clipBehavior: Clip.antiAlias,
                            child: InkWell(
                              onTap: () => setState(() {
                                emailController.text = eligibleUsers[i].email;
                              }),
                              child: Container(
                                width: double.infinity,
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 12,
                                  vertical: 8,
                                ),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      eligibleUsers[i].name.trim().isNotEmpty
                                          ? eligibleUsers[i].name
                                          : eligibleUsers[i].email,
                                      style: TextStyle(
                                        fontWeight: FontWeight.w600,
                                        fontSize: 13,
                                        color: palette.adminInk,
                                      ),
                                    ),
                                    Text(
                                      eligibleUsers[i].email,
                                      style: TextStyle(
                                        fontSize: 11,
                                        color: palette.adminMuted,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        ],
                      ],
                    ],
                  ),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(dialogContext).pop(),
                  child: const Text('Cancel'),
                ),
                FilledButton(
                  key: const Key('submit_add_admin_button'),
                  onPressed: !canSubmit
                      ? null
                      : () async {
                          setState(() {
                            localSubmitting = true;
                            inlineError = null;
                          });
                          final err = await onSubmitEmail(emailController.text);
                          if (dialogContext.mounted) {
                            setState(() {
                              localSubmitting = false;
                              inlineError = err;
                            });
                            if (err == null) Navigator.of(dialogContext).pop();
                          }
                        },
                  style: FilledButton.styleFrom(
                    backgroundColor: palette.primary,
                    foregroundColor: Colors.white,
                  ),
                  child: const Text('Grant Admin'),
                ),
              ],
            );
          },
        );
      },
    );
  } finally {
    emailController.dispose();
  }
}

Future<void> showRevokeAdminConfirmDialog({
  required BuildContext context,
  required UserModel user,
  required VoidCallback onConfirm,
}) {
  final label = user.name.trim().isNotEmpty ? user.name : user.email;
  return showDialog<void>(
    context: context,
    builder: (dialogContext) => AlertDialog(
      title: const Text('Remove Admin Access'),
      content: Text(
        'Demote $label (${user.email}) back to a standard user account?',
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(dialogContext).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(
          key: const Key('confirm_revoke_admin_button'),
          onPressed: () {
            Navigator.of(dialogContext).pop();
            onConfirm();
          },
          style: FilledButton.styleFrom(
            backgroundColor: DoctorCareColors.dangerRed,
            foregroundColor: Colors.white,
          ),
          child: const Text('Remove Admin'),
        ),
      ],
    ),
  );
}

class _DialogErrorBanner extends StatelessWidget {
  const _DialogErrorBanner({required this.message});
  final String message;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: palette.danger.withValues(alpha: 0.10),
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: palette.danger.withValues(alpha: 0.35)),
      ),
      child: Row(
        children: [
          Icon(Icons.error_outline, size: 18, color: palette.danger),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              message,
              style: TextStyle(fontSize: 12, color: palette.danger),
            ),
          ),
        ],
      ),
    );
  }
}
