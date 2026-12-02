import 'dart:async';

import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/material.dart';

import 'data/auth_repository.dart';
import 'firebase_options.dart';
import 'models/models.dart';
import 'ui/components/liquid_glass.dart';
import 'ui/screens/admin_dashboard_screen.dart';
import 'ui/screens/auth_screen.dart';
import 'ui/screens/patient_app.dart';
import 'ui/theme/doctor_care_theme.dart';
import 'utils/firestore_error_handler.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Firebase.initializeApp(
    options: DefaultFirebaseOptions.currentPlatform,
  );
  runApp(const DoctorCareApp());
}

class DoctorCareApp extends StatelessWidget {
  const DoctorCareApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Doctor Care',
      debugShowCheckedModeBanner: false,
      themeMode: ThemeMode.system,
      theme: DoctorCareTheme.light(),
      darkTheme: DoctorCareTheme.dark(),
      home: const DoctorCareRoot(),
    );
  }
}

class DoctorCareRoot extends StatefulWidget {
  const DoctorCareRoot({super.key});

  @override
  State<DoctorCareRoot> createState() => _DoctorCareRootState();
}

class _DoctorCareRootState extends State<DoctorCareRoot> {
  late final AuthRepository _authRepository;
  StreamSubscription<User?>? _authSub;

  User? _authUser;
  bool _autoSignInChecked = false;
  bool _isSigningIn = false;
  String? _authError;

  String? _activeUid;
  UiState<UserModel> _profileState = const UiLoading();

  @override
  void initState() {
    super.initState();
    _authRepository = AuthRepository();
    _initAuth();
  }

  Future<void> _initAuth() async {
    _authUser = _authRepository.currentUser;
    if (_authUser == null) {
      await _authRepository.attemptAutoSignIn();
      _authUser = _authRepository.currentUser;
    }

    if (mounted) {
      setState(() => _autoSignInChecked = true);
      if (_authUser != null) {
        _syncProfileFor(_authUser!);
      }
    }

    _authSub = _authRepository.authStateChanges().listen((user) {
      if (!mounted) return;
      setState(() {
        _authUser = user;
        if (user == null) {
          _activeUid = null;
          _profileState = const UiLoading();
        }
      });
      if (user != null && _activeUid != user.uid) {
        _syncProfileFor(user);
      }
    });
  }

  Future<void> _syncProfileFor(User user) async {
    final targetUid = user.uid;
    setState(() {
      _activeUid = targetUid;
      _profileState = const UiLoading();
    });
    try {
      final profile = await _authRepository.loadOrCreateProfile(user);
      if (!mounted || _authUser?.uid != targetUid) return;
      setState(() {
        _profileState = UiSuccess(profile);
      });
    } catch (e) {
      if (!mounted || _authUser?.uid != targetUid) return;
      setState(() {
        _profileState = UiError(describeError(e));
      });
    }
  }

  Future<void> _handleGoogleSignIn() async {
    if (_isSigningIn) return;
    setState(() {
      _isSigningIn = true;
      _authError = null;
    });
    try {
      await _authRepository.signInWithGoogle();
      if (!mounted) return;
      setState(() {
        _isSigningIn = false;
        _authError = null;
      });
    } on AuthCancelledException {
      if (!mounted) return;
      setState(() => _isSigningIn = false);
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _isSigningIn = false;
        _authError = describeError(e);
      });
    }
  }

  Future<void> _handleSignOut() async {
    await _authRepository.signOut();
    if (!mounted) return;
    setState(() {
      _authError = null;
    });
  }

  @override
  void dispose() {
    _authSub?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);

    if (!_autoSignInChecked && _authUser == null) {
      return Scaffold(
        body: DoctorCareBackdrop(
          child: Center(
            child: CircularProgressIndicator(color: palette.primary),
          ),
        ),
      );
    }

    final currentUser = _authUser;
    if (currentUser == null) {
      return AuthScreen(
        isSigningIn: _isSigningIn,
        errorMessage: _authError,
        onGoogleSignInClick: _handleGoogleSignIn,
      );
    }

    return switch (_profileState) {
      UiLoading<UserModel>() => Scaffold(
          body: DoctorCareBackdrop(
            child: Center(
              child: CircularProgressIndicator(color: palette.primary),
            ),
          ),
        ),
      UiError<UserModel>(:final message) => Scaffold(
          body: DoctorCareBackdrop(
            child: Center(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      message,
                      textAlign: TextAlign.center,
                      style: Theme.of(context)
                          .textTheme
                          .bodyLarge
                          ?.copyWith(color: palette.danger),
                    ),
                    const SizedBox(height: 16),
                    FilledButton(
                      key: const Key('retry_profile_button'),
                      onPressed: () => _syncProfileFor(currentUser),
                      style: FilledButton.styleFrom(
                        backgroundColor: palette.primary,
                        foregroundColor: Colors.white,
                      ),
                      child: const Text('Retry'),
                    ),
                    const SizedBox(height: 8),
                    OutlinedButton(
                      key: const Key('error_sign_out_button'),
                      onPressed: _handleSignOut,
                      child: const Text('Sign out'),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      UiSuccess<UserModel>(:final data) => data.isAdmin
          ? AdminDashboardScreen(
              key: ValueKey('admin_${data.uid}'),
              currentUser: data,
              onSignOutClick: _handleSignOut,
            )
          : PatientApp(
              key: ValueKey('patient_${data.uid}'),
              user: data,
              onSignOutClick: _handleSignOut,
            ),
    };
  }
}
