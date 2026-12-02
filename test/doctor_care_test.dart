import 'package:doctor_care/models/models.dart';
import 'package:doctor_care/ui/screens/auth_screen.dart';
import 'package:doctor_care/ui/theme/doctor_care_theme.dart';
import 'package:doctor_care/utils/slot_generator.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('UserModel', () {
    test('recognizes kenjirobenji@gmail.com case-insensitively as supervisor',
        () {
      expect(UserModel.isSupervisorEmail('kenjirobenji@gmail.com'), isTrue);
      expect(UserModel.isSupervisorEmail('  KENJIROBENJI@GMAIL.COM '), isTrue);
      expect(UserModel.isSupervisorEmail('other@gmail.com'), isFalse);
      expect(UserModel.isSupervisorEmail(null), isFalse);
    });

    test('normalizes roles and computes admin/supervisor flags', () {
      const sup = UserModel(id: 'u1', role: 'supervisor');
      expect(sup.isSupervisor, isTrue);
      expect(sup.isAdmin, isTrue);
      expect(sup.uid, 'u1');

      const adm = UserModel(id: 'u2', userId: 'u2_custom', role: 'ADMIN');
      expect(adm.isSupervisor, isFalse);
      expect(adm.isAdmin, isTrue);
      expect(adm.uid, 'u2_custom');

      const usr = UserModel(id: 'u3', role: 'patient');
      expect(usr.isSupervisor, isFalse);
      expect(usr.isAdmin, isFalse);
      expect(UserModel.normalizeRole('patient'), 'user');
    });
  });

  group('AppointmentModel', () {
    test('formats UTC slot keys as yyyyMMddHHmm', () {
      final utc = DateTime.utc(2026, 12, 5, 9, 30);
      expect(
        AppointmentModel.formatSlotKey(utc.millisecondsSinceEpoch),
        '202612050930',
      );
    });

    test('normalizes statuses accurately', () {
      expect(AppointmentModel.normalizeStatus('booked'), 'confirmed');
      expect(AppointmentModel.normalizeStatus('canceled'), 'cancelled');
      expect(AppointmentModel.normalizeStatus('no-show'), 'no_show');
      expect(AppointmentModel.normalizeStatus('completed'), 'completed');

      const cancelled = AppointmentModel(status: 'cancelled');
      expect(cancelled.isCancelled, isTrue);
      expect(cancelled.isConfirmed, isFalse);
    });
  });

  group('SlotGenerator', () {
    test('generates slots excluding booked slots, daysOff, and lead time', () {
      final doctor = DoctorModel(
        id: 'doc1',
        name: 'Dr. Sarah Mansour',
        specialty: 'Cardiology',
        active: true,
        slotDurationMin: 30,
        schedule: const {
          'mon': [TimeRange(start: '09:00', end: '11:00')],
          'tue': [],
          'wed': [],
          'thu': [],
          'fri': [],
          'sat': [],
          'sun': [],
        },
        daysOff: const ['2026-12-14'],
      );

      // Monday 2026-12-07
      final monday = DateTime(2026, 12, 7);
      final bookedKey = AppointmentModel.formatSlotKey(
        DateTime(2026, 12, 7, 9, 30).millisecondsSinceEpoch,
      );

      final slots = SlotGenerator.slotsFor(
        doctor: doctor,
        dayMillis: monday.millisecondsSinceEpoch,
        bookedSlotKeys: {bookedKey},
        currentTimeMillis: DateTime(2026, 12, 7, 8, 15).millisecondsSinceEpoch,
        minLeadTimeMillis: 60 * 60000,
      );

      // Cutoff is 09:15 -> 09:00 excluded by lead time, 09:30 excluded by bookedSlots
      expect(
        slots,
        [
          DateTime(2026, 12, 7, 10, 0).millisecondsSinceEpoch,
          DateTime(2026, 12, 7, 10, 30).millisecondsSinceEpoch,
        ],
      );

      // Day off Monday 2026-12-14
      expect(
        SlotGenerator.isSelectableDay(
          doctor,
          DateTime(2026, 12, 14).millisecondsSinceEpoch,
        ),
        isFalse,
      );
      // Tuesday has empty schedule
      expect(
        SlotGenerator.isSelectableDay(
          doctor,
          DateTime(2026, 12, 8).millisecondsSinceEpoch,
        ),
        isFalse,
      );
    });
  });

  group('AuthScreen widget', () {
    testWidgets('renders title, CTA button, and error message in light & dark',
        (tester) async {
      await tester.pumpWidget(
        MaterialApp(
          theme: DoctorCareTheme.light(),
          darkTheme: DoctorCareTheme.dark(),
          themeMode: ThemeMode.dark,
          home: AuthScreen(
            isSigningIn: false,
            errorMessage: 'Sample auth error',
            onGoogleSignInClick: () {},
          ),
        ),
      );

      expect(find.text('Doctor Care'), findsOneWidget);
      expect(find.text('Welcome Back'), findsOneWidget);
      expect(find.text('Sign in with Google'), findsOneWidget);
      expect(find.text('Sample auth error'), findsOneWidget);
    });
  });
}
