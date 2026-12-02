import 'package:flutter/material.dart';

import '../../models/models.dart';
import '../theme/doctor_care_theme.dart';

Future<void> showPatientProfileSheet({
  required BuildContext context,
  required UserModel user,
  required VoidCallback onSignOutClick,
}) {
  return showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    backgroundColor: Theme.of(context).colorScheme.surface,
    shape: const RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
    ),
    builder: (sheetContext) {
      final palette = DoctorCareTheme.paletteOf(sheetContext);
      final textTheme = Theme.of(sheetContext).textTheme;
      return SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.only(top: 12, bottom: 24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 36,
                height: 4,
                decoration: BoxDecoration(
                  color: palette.muted.withValues(alpha: 0.35),
                  borderRadius: BorderRadius.circular(2),
                ),
              ),
              const SizedBox(height: 8),
              Padding(
                padding: const EdgeInsets.symmetric(
                  horizontal: 20,
                  vertical: 12,
                ),
                child: Row(
                  children: [
                    Container(
                      width: 44,
                      height: 44,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: palette.tint,
                      ),
                      alignment: Alignment.center,
                      child: Icon(
                        Icons.person_outline,
                        color: palette.glassActiveContent,
                      ),
                    ),
                    const SizedBox(width: 14),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            user.name.trim().isNotEmpty
                                ? user.name
                                : 'Your profile',
                            style: textTheme.titleMedium?.copyWith(
                              color: palette.ink,
                            ),
                          ),
                          if (user.email.trim().isNotEmpty)
                            Text(
                              user.email,
                              style: textTheme.bodySmall?.copyWith(
                                color: palette.muted,
                              ),
                            ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              InkWell(
                key: const Key('sign_out_button'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  onSignOutClick();
                },
                child: Container(
                  width: double.infinity,
                  constraints: const BoxConstraints(minHeight: 52),
                  padding: const EdgeInsets.symmetric(
                    horizontal: 20,
                    vertical: 12,
                  ),
                  child: Row(
                    children: [
                      Icon(Icons.logout_rounded, color: palette.danger),
                      const SizedBox(width: 16),
                      Text(
                        'Sign out',
                        style: textTheme.bodyLarge?.copyWith(
                          color: palette.danger,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ),
        ),
      );
    },
  );
}
