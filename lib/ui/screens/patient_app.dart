import 'dart:async';

import 'package:flutter/material.dart';

import '../../controllers/patient_controller.dart';
import '../../models/models.dart';
import '../components/liquid_glass.dart';
import '../theme/doctor_care_theme.dart';
import 'appointments_screen.dart';
import 'doctor_details_screen.dart';
import 'home_screen.dart';
import 'patient_profile_sheet.dart';

class PatientApp extends StatefulWidget {
  const PatientApp({
    super.key,
    required this.user,
    required this.onSignOutClick,
  });

  final UserModel user;
  final VoidCallback onSignOutClick;

  @override
  State<PatientApp> createState() => _PatientAppState();
}

class _PatientAppState extends State<PatientApp> {
  late final PatientController _controller;
  StreamSubscription<PatientUiEvent>? _eventsSub;

  int _selectedTabIndex = 0;
  String? _selectedDoctorId;
  bool _profileSheetOpen = false;

  String? _toastMessage;
  bool _toastIsError = false;
  Timer? _toastTimer;

  @override
  void initState() {
    super.initState();
    _controller = PatientController(currentUserId: widget.user.uid);
    _eventsSub = _controller.events.listen((event) {
      if (event is PatientShowMessageEvent && mounted) {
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

  Future<void> _openProfileSheet() async {
    setState(() => _profileSheetOpen = true);
    await showPatientProfileSheet(
      context: context,
      user: widget.user,
      onSignOutClick: widget.onSignOutClick,
    );
    if (mounted) {
      setState(() => _profileSheetOpen = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final mediaPadding = MediaQuery.paddingOf(context);

    return Scaffold(
      body: DoctorCareBackdrop(
        child: LayoutBuilder(
          builder: (context, constraints) {
            final useRail = constraints.maxWidth >= 600;
            final isDoctorDetails = _selectedDoctorId != null;
            final showFloatingBottomBar = !useRail && !isDoctorDetails;
            final bottomOverlayPadding =
                showFloatingBottomBar ? 96.0 : 20.0;

            return Stack(
              children: [
                Row(
                  children: [
                    if (useRail && !isDoctorDetails)
                      SafeArea(
                        right: false,
                        child: Padding(
                          padding: const EdgeInsets.only(
                            left: 14,
                            top: 12,
                            bottom: 12,
                          ),
                          child: Center(
                            child: LiquidGlassSurface(
                              borderRadius: 28,
                              child: Padding(
                                padding: const EdgeInsets.symmetric(
                                  vertical: 12,
                                  horizontal: 6,
                                ),
                                child: IntrinsicHeight(
                                  child: NavigationRail(
                                    backgroundColor: Colors.transparent,
                                    selectedIndex: _profileSheetOpen
                                        ? 2
                                        : _selectedTabIndex,
                                    onDestinationSelected: (index) {
                                      if (index == 2) {
                                        _openProfileSheet();
                                      } else {
                                        setState(() {
                                          _selectedTabIndex = index;
                                          _selectedDoctorId = null;
                                        });
                                      }
                                    },
                                    indicatorColor: palette.glassActivePillBg,
                                    selectedIconTheme: IconThemeData(
                                      color: palette.glassActiveContent,
                                    ),
                                    unselectedIconTheme: IconThemeData(
                                      color: palette.glassInactiveContent,
                                    ),
                                    selectedLabelTextStyle: TextStyle(
                                      color: palette.glassActiveContent,
                                      fontWeight: FontWeight.w600,
                                      fontSize: 12,
                                    ),
                                    unselectedLabelTextStyle: TextStyle(
                                      color: palette.glassInactiveContent,
                                      fontWeight: FontWeight.w500,
                                      fontSize: 12,
                                    ),
                                    labelType: NavigationRailLabelType.all,
                                    destinations: const [
                                      NavigationRailDestination(
                                        icon: Icon(Icons.home_outlined),
                                        selectedIcon: Icon(Icons.home_rounded),
                                        label: Text('Home'),
                                      ),
                                      NavigationRailDestination(
                                        icon: Icon(Icons.event_note_outlined),
                                        selectedIcon:
                                            Icon(Icons.event_note_rounded),
                                        label: Text('Appointments'),
                                      ),
                                      NavigationRailDestination(
                                        icon: Icon(Icons.person_outline),
                                        selectedIcon:
                                            Icon(Icons.person_rounded),
                                        label: Text('Profile'),
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    Expanded(
                      child: isDoctorDetails
                          ? DoctorDetailsScreen(
                              doctorId: _selectedDoctorId!,
                              controller: _controller,
                              onBackClick: () =>
                                  setState(() => _selectedDoctorId = null),
                            )
                          : (_selectedTabIndex == 0
                              ? HomeScreen(
                                  user: widget.user,
                                  controller: _controller,
                                  bottomOverlayPadding: bottomOverlayPadding,
                                  onDoctorSelected: (doctor) => setState(
                                    () => _selectedDoctorId = doctor.id,
                                  ),
                                )
                              : AppointmentsScreen(
                                  controller: _controller,
                                  bottomOverlayPadding: bottomOverlayPadding,
                                )),
                    ),
                  ],
                ),

                if (showFloatingBottomBar)
                  Positioned(
                    bottom: 0,
                    left: 0,
                    right: 0,
                    child: Align(
                      alignment: Alignment.bottomCenter,
                      child: Padding(
                        padding: EdgeInsets.only(
                          left: 16,
                          right: 16,
                          top: 12,
                          bottom: mediaPadding.bottom + 12,
                        ),
                        child: LiquidGlassBottomNavBar(
                          destinations: [
                            GlassNavDestination(
                              label: 'Home',
                              selectedIcon: Icons.home_rounded,
                              unselectedIcon: Icons.home_outlined,
                              selected:
                                  _selectedTabIndex == 0 && !_profileSheetOpen,
                              onTap: () => setState(() {
                                _selectedTabIndex = 0;
                                _selectedDoctorId = null;
                              }),
                            ),
                            GlassNavDestination(
                              label: 'Appointments',
                              selectedIcon: Icons.event_note_rounded,
                              unselectedIcon: Icons.event_note_outlined,
                              selected:
                                  _selectedTabIndex == 1 && !_profileSheetOpen,
                              onTap: () => setState(() {
                                _selectedTabIndex = 1;
                                _selectedDoctorId = null;
                              }),
                            ),
                            GlassNavDestination(
                              label: 'Profile',
                              selectedIcon: Icons.person_rounded,
                              unselectedIcon: Icons.person_outline,
                              selected: _profileSheetOpen,
                              onTap: _openProfileSheet,
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),

                if (_toastMessage != null)
                  Positioned(
                    left: 16,
                    right: 16,
                    bottom: mediaPadding.bottom +
                        (showFloatingBottomBar
                            ? 92
                            : (isDoctorDetails ? 96 : 16)),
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
            );
          },
        ),
      ),
    );
  }
}
