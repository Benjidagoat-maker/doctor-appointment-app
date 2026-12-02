import 'package:flutter/material.dart';

import '../../controllers/patient_controller.dart';
import '../../models/models.dart';
import '../components/doctor_avatar.dart';
import '../components/liquid_glass.dart';
import '../theme/doctor_care_theme.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({
    super.key,
    required this.user,
    required this.controller,
    required this.bottomOverlayPadding,
    required this.onDoctorSelected,
  });

  final UserModel user;
  final PatientController controller;
  final double bottomOverlayPadding;
  final ValueChanged<DoctorModel> onDoctorSelected;

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  late final TextEditingController _searchController;

  @override
  void initState() {
    super.initState();
    _searchController = TextEditingController(
      text: widget.controller.searchQuery,
    );
  }

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;
    final mediaPadding = MediaQuery.paddingOf(context);

    final trimmedName = widget.user.name.trim();
    final nameFirstPart = trimmedName.isNotEmpty
        ? trimmedName.split(RegExp(r'\s+')).first
        : '';
    final emailPrefix = widget.user.email.split('@').first.trim();
    final firstName = nameFirstPart.isNotEmpty
        ? nameFirstPart
        : (emailPrefix.isNotEmpty ? emailPrefix : 'there');

    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final searchQuery = widget.controller.searchQuery;
        final selectedSpecialty = widget.controller.selectedSpecialty;
        final doctorsState = widget.controller.filteredDoctorsState;
        final activeCount = doctorsState is UiSuccess<List<DoctorModel>>
            ? doctorsState.data.where((d) => d.active).length
            : 0;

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
                        top: mediaPadding.top + 92,
                        bottom: mediaPadding.bottom + widget.bottomOverlayPadding,
                      ),
                      sliver: SliverList.list(
                        children: [
                          TextField(
                            key: const Key('doctor_search_input'),
                            controller: _searchController,
                            onChanged: widget.controller.updateSearchQuery,
                            textInputAction: TextInputAction.search,
                            style: TextStyle(color: palette.ink),
                            decoration: InputDecoration(
                              hintText: 'Search doctor or specialty',
                              hintStyle: TextStyle(color: palette.muted),
                              prefixIcon: Icon(
                                Icons.search_rounded,
                                color: palette.muted,
                              ),
                              suffixIcon: searchQuery.isNotEmpty
                                  ? IconButton(
                                      key: const Key('clear_search_button'),
                                      tooltip: 'Clear search',
                                      onPressed: () {
                                        _searchController.clear();
                                        widget.controller.updateSearchQuery('');
                                      },
                                      icon: Icon(
                                        Icons.clear_outlined,
                                        color: palette.muted,
                                      ),
                                    )
                                  : null,
                              filled: true,
                              fillColor: palette.cardSurface,
                              border: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(16),
                                borderSide:
                                    BorderSide(color: palette.cardBorder),
                              ),
                              enabledBorder: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(16),
                                borderSide:
                                    BorderSide(color: palette.cardBorder),
                              ),
                              focusedBorder: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(16),
                                borderSide: BorderSide(
                                  color: palette.primary,
                                  width: 1.6,
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 12),
                          SizedBox(
                            height: 48,
                            child: ListView.separated(
                              scrollDirection: Axis.horizontal,
                              itemCount: DoctorModel.specialties.length,
                              separatorBuilder: (_, _) =>
                                  const SizedBox(width: 8),
                              itemBuilder: (context, index) {
                                final specialty =
                                    DoctorModel.specialties[index];
                                final selected =
                                    selectedSpecialty == specialty;
                                return FilterChip(
                                  key: Key(
                                    'specialty_chip_${specialty.toLowerCase().replaceAll(' ', '_')}',
                                  ),
                                  selected: selected,
                                  showCheckmark: false,
                                  onSelected: (_) => widget.controller
                                      .selectSpecialty(specialty),
                                  label: Text(
                                    specialty,
                                    style: TextStyle(
                                      fontWeight: selected
                                          ? FontWeight.w600
                                          : FontWeight.w500,
                                      color: selected
                                          ? Colors.white
                                          : palette.ink,
                                    ),
                                  ),
                                  backgroundColor: palette.cardSurface,
                                  selectedColor: palette.primary,
                                  side: BorderSide(
                                    color: selected
                                        ? palette.primary
                                        : palette.cardBorder,
                                  ),
                                  shape: const StadiumBorder(),
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 10,
                                    vertical: 10,
                                  ),
                                );
                              },
                            ),
                          ),
                          const SizedBox(height: 16),
                          Text(
                            'Doctors',
                            style: textTheme.titleLarge?.copyWith(
                              color: palette.ink,
                            ),
                          ),
                          const SizedBox(height: 12),
                          ..._buildDoctorsContent(
                            context: context,
                            palette: palette,
                            textTheme: textTheme,
                            state: doctorsState,
                            searchQuery: searchQuery,
                            selectedSpecialty: selectedSpecialty,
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
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Text(
                                  'Hello, $firstName',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: textTheme.labelMedium?.copyWith(
                                    color: palette.muted,
                                  ),
                                ),
                                Text(
                                  'Find your doctor',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: textTheme.titleLarge?.copyWith(
                                    color: palette.ink,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 10),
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
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Container(
                                  width: 7,
                                  height: 7,
                                  decoration: BoxDecoration(
                                    shape: BoxShape.circle,
                                    color: palette.success,
                                  ),
                                ),
                                const SizedBox(width: 6),
                                Text(
                                  '$activeCount ready',
                                  style: textTheme.labelMedium?.copyWith(
                                    color: palette.glassActiveContent,
                                  ),
                                ),
                              ],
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

  List<Widget> _buildDoctorsContent({
    required BuildContext context,
    required DoctorCarePalette palette,
    required TextTheme textTheme,
    required UiState<List<DoctorModel>> state,
    required String searchQuery,
    required String selectedSpecialty,
  }) {
    switch (state) {
      case UiLoading<List<DoctorModel>>():
        return [
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 72),
            child: Center(
              child: CircularProgressIndicator(color: palette.primary),
            ),
          ),
        ];
      case UiError<List<DoctorModel>>(:final message):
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
      case UiSuccess<List<DoctorModel>>(:final data):
        if (data.isEmpty) {
          final isUnfiltered =
              searchQuery.trim().isEmpty && selectedSpecialty == 'All';
          return [
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 56, horizontal: 16),
              child: Column(
                children: [
                  Icon(Icons.search_off_outlined, size: 48, color: palette.muted),
                  const SizedBox(height: 12),
                  Text(
                    isUnfiltered
                        ? 'No doctors registered yet.'
                        : 'No matching doctors found.',
                    textAlign: TextAlign.center,
                    style: textTheme.bodyLarge?.copyWith(color: palette.muted),
                  ),
                ],
              ),
            ),
          ];
        }

        return [
          for (int i = 0; i < data.length; i++) ...[
            if (i > 0) const SizedBox(height: 12),
            _DoctorCard(
              doctor: data[i],
              onBookClick: () => widget.onDoctorSelected(data[i]),
            ),
          ],
        ];
    }
  }
}

class _DoctorCard extends StatelessWidget {
  const _DoctorCard({
    required this.doctor,
    required this.onBookClick,
  });

  final DoctorModel doctor;
  final VoidCallback onBookClick;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;

    return Material(
      key: Key('doctor_card_${doctor.id}'),
      color: palette.cardSurface,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(18),
        side: BorderSide(color: palette.cardBorder),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: doctor.active ? onBookClick : null,
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Row(
            children: [
              DoctorAvatar(
                name: doctor.name,
                avatarUrl: doctor.avatarUrl,
                size: 56,
                containerColor: palette.tint,
                contentColor: palette.glassActiveContent,
                showStatusDot: true,
                isOnline: doctor.active,
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      doctor.name,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: textTheme.titleMedium?.copyWith(
                        color: palette.ink,
                      ),
                    ),
                    const SizedBox(height: 3),
                    Text(
                      doctor.specialty,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: textTheme.bodyMedium?.copyWith(
                        color: palette.muted,
                      ),
                    ),
                    if (doctor.clinicAddress.trim().isNotEmpty) ...[
                      const SizedBox(height: 2),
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
              FilledButton(
                key: Key('book_doctor_button_${doctor.id}'),
                onPressed: doctor.active ? onBookClick : null,
                style: FilledButton.styleFrom(
                  backgroundColor: palette.primary,
                  foregroundColor: Colors.white,
                  disabledBackgroundColor: palette.disabled,
                  disabledForegroundColor: palette.muted,
                  minimumSize: const Size(72, 48),
                  padding: const EdgeInsets.symmetric(
                    horizontal: 18,
                    vertical: 10,
                  ),
                  shape: const StadiumBorder(),
                ),
                child: const Text(
                  'Book',
                  style: TextStyle(fontWeight: FontWeight.w600),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
