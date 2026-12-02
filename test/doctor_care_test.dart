import 'package:doctor_care/config/firebase_constants.dart';
import 'package:doctor_care/models/models.dart';
import 'package:doctor_care/ui/components/doctor_avatar.dart';
import 'package:doctor_care/ui/components/liquid_glass.dart';
import 'package:doctor_care/ui/screens/auth_screen.dart';
import 'package:doctor_care/ui/theme/doctor_care_theme.dart';
import 'package:doctor_care/utils/slot_generator.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('Firebase constants', () {
    test('uses exact named Firestore database ID and Web OAuth Client ID', () {
      expect(
        kFirestoreDatabaseId,
        'ai-studio-android-doctorap-a384b20a-e481-4829-940e-f814a4aa418d',
      );
      expect(
        kWebOAuthClientId,
        '543153933793-c19h8pvbrcs7v7383hp9867d4n413hri.apps.googleusercontent.com',
      );
    });
  });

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

      expect(
        slots,
        [
          DateTime(2026, 12, 7, 10, 0).millisecondsSinceEpoch,
          DateTime(2026, 12, 7, 10, 30).millisecondsSinceEpoch,
        ],
      );

      expect(
        SlotGenerator.isSelectableDay(
          doctor,
          DateTime(2026, 12, 14).millisecondsSinceEpoch,
        ),
        isFalse,
      );
      expect(
        SlotGenerator.isSelectableDay(
          doctor,
          DateTime(2026, 12, 8).millisecondsSinceEpoch,
        ),
        isFalse,
      );
    });
  });

  group('Theme & Widgets', () {
    test('dark theme uses dark surfaces rather than white backgrounds', () {
      final dark = DoctorCareTheme.dark();
      expect(dark.brightness, Brightness.dark);
      expect(dark.colorScheme.surface, isNot(Colors.white));
      expect(dark.dialogTheme.backgroundColor, isNot(Colors.white));
      expect(
        dark.textTheme.headlineLarge?.fontFamily,
        DoctorCareTheme.displayFontFamily,
      );
      expect(
        dark.textTheme.bodyMedium?.fontFamily,
        DoctorCareTheme.bodyFontFamily,
      );
    });

    testWidgets('AuthScreen renders title, CTA button, and error in dark mode',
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

    testWidgets('DoctorAvatar and LiquidGlassBottomNavBar render and handle taps',
        (tester) async {
      var tapped = -1;
      await tester.pumpWidget(
        MaterialApp(
          theme: DoctorCareTheme.light(),
          home: Scaffold(
            body: DoctorCareBackdrop(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const DoctorAvatar(
                    name: 'Sarah Mansour',
                    avatarUrl: '',
                    showStatusDot: true,
                    isOnline: true,
                  ),
                  LiquidGlassBottomNavBar(
                    destinations: [
                      GlassNavDestination(
                        label: 'Home',
                        selectedIcon: Icons.home_rounded,
                        unselectedIcon: Icons.home_outlined,
                        selected: true,
                        onTap: () => tapped = 0,
                      ),
                      GlassNavDestination(
                        label: 'Appointments',
                        selectedIcon: Icons.event_note_rounded,
                        unselectedIcon: Icons.event_note_outlined,
                        selected: false,
                        onTap: () => tapped = 1,
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ),
        ),
      );

      expect(find.text('S'), findsOneWidget);
      expect(find.text('Home'), findsOneWidget);
      expect(find.text('Appointments'), findsOneWidget);

      await tester.tap(find.text('Appointments'));
      expect(tapped, 1);
    });
  });
}
