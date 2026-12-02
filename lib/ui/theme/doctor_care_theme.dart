import 'package:flutter/material.dart';

class DoctorCareColors {
  const DoctorCareColors._();

  // Patient Mint/Teal Design Tokens (Light Defaults)
  static const Color patientPrimary = Color(0xFF0F766E);
  static const Color patientBackground = Color(0xFFF3F7F6);
  static const Color patientSurface = Color(0xFFFFFFFF);
  static const Color patientInk = Color(0xFF12201F);
  static const Color patientMuted = Color(0xFF5B6B69);
  static const Color patientBorder = Color(0xFFDCE6E4);
  static const Color patientTint = Color(0xFFD9EFEB);
  static const Color patientDisabled = Color(0xFFEEF2F1);
  static const Color patientBannerInk = Color(0xFF0B3F3B);
  static const Color patientSegmentTrack = Color(0xFFE4ECEA);

  // Semantic Status Colors
  static const Color successGreen = Color(0xFF10B981);
  static const Color dangerRed = Color(0xFFEF4444);
  static const Color dangerRedDarkMode = Color(0xFFF87171);
  static const Color warningAmber = Color(0xFFD97706);
  static const Color warningAmberBg = Color(0x24F59E0B);

  static const Color adminEmeraldPrimary = Color(0xFF059669);
  static const Color adminEmeraldBright = Color(0xFF10B981);
  static const Color adminEmeraldLight = Color(0xFF34D399);

  static const LinearGradient adminGreenGradient = LinearGradient(
    colors: [Color(0xFF047857), Color(0xFF10B981)],
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
  );
}

@immutable
class DoctorCarePalette extends ThemeExtension<DoctorCarePalette> {
  const DoctorCarePalette({
    required this.isDark,
    required this.background,
    required this.backgroundTop,
    required this.backgroundMid,
    required this.backgroundBottom,
    required this.orbPrimary,
    required this.orbSecondary,
    required this.orbAccent,
    required this.cardSurface,
    required this.cardBorder,
    required this.ink,
    required this.muted,
    required this.primary,
    required this.onPrimary,
    required this.tint,
    required this.bannerInk,
    required this.disabled,
    required this.segmentTrack,
    required this.segmentSelected,
    required this.danger,
    required this.success,
    required this.glassTint,
    required this.glassBackdropBase,
    required this.glassFallbackTint,
    required this.glassBorder,
    required this.glassTopHighlight,
    required this.glassSheenTop,
    required this.glassShadow,
    required this.glassActivePillBg,
    required this.glassActivePillBorder,
    required this.glassActiveContent,
    required this.glassInactiveContent,
    required this.adminBgTop,
    required this.adminBgMid,
    required this.adminBgBottom,
    required this.adminCardSurface,
    required this.adminGlassBorder,
    required this.adminInk,
    required this.adminMuted,
    required this.adminAccent,
  });

  final bool isDark;
  final Color background;
  final Color backgroundTop;
  final Color backgroundMid;
  final Color backgroundBottom;
  final Color orbPrimary;
  final Color orbSecondary;
  final Color orbAccent;
  final Color cardSurface;
  final Color cardBorder;
  final Color ink;
  final Color muted;
  final Color primary;
  final Color onPrimary;
  final Color tint;
  final Color bannerInk;
  final Color disabled;
  final Color segmentTrack;
  final Color segmentSelected;
  final Color danger;
  final Color success;
  final Color glassTint;
  final Color glassBackdropBase;
  final Color glassFallbackTint;
  final Color glassBorder;
  final Color glassTopHighlight;
  final Color glassSheenTop;
  final Color glassShadow;
  final Color glassActivePillBg;
  final Color glassActivePillBorder;
  final Color glassActiveContent;
  final Color glassInactiveContent;
  final Color adminBgTop;
  final Color adminBgMid;
  final Color adminBgBottom;
  final Color adminCardSurface;
  final Color adminGlassBorder;
  final Color adminInk;
  final Color adminMuted;
  final Color adminAccent;

  static const DoctorCarePalette light = DoctorCarePalette(
    isDark: false,
    background: Color(0xFFEFF7F3),
    backgroundTop: Color(0xFFDDF3E8),
    backgroundMid: Color(0xFFF2F9F6),
    backgroundBottom: Color(0xFFD1EDE0),
    orbPrimary: Color(0x4210B981),
    orbSecondary: Color(0x36059669),
    orbAccent: Color(0x2E34D399),
    cardSurface: Color(0xEBFFFFFF),
    cardBorder: Color(0xFFCEE4DA),
    ink: Color(0xFF0F211B),
    muted: Color(0xFF4D645B),
    primary: Color(0xFF059669),
    onPrimary: Colors.white,
    tint: Color(0xFFD5F3E6),
    bannerInk: Color(0xFF064E3B),
    disabled: Color(0xFFE5EFEA),
    segmentTrack: Color(0xB8DAEBE3),
    segmentSelected: Color(0xF5FFFFFF),
    danger: Color(0xFFB42318),
    success: Color(0xFF10B981),
    glassTint: Color(0x8CFFFFFF),
    glassBackdropBase: Color(0x33DDF3E8),
    glassFallbackTint: Color(0xE0FFFFFF),
    glassBorder: Color(0xB3FFFFFF),
    glassTopHighlight: Color(0xE6FFFFFF),
    glassSheenTop: Color(0x40FFFFFF),
    glassShadow: Color(0x2E062E22),
    glassActivePillBg: Color(0x26059669),
    glassActivePillBorder: Color(0x3D059669),
    glassActiveContent: Color(0xFF047857),
    glassInactiveContent: Color(0xFF394F46),
    adminBgTop: Color(0xFFE2F5EC),
    adminBgMid: Color(0xFFF2FAF6),
    adminBgBottom: Color(0xFFD4EFE2),
    adminCardSurface: Color(0xEBFFFFFF),
    adminGlassBorder: Color(0x33059669),
    adminInk: Color(0xFF0B211A),
    adminMuted: Color(0xFF4F665D),
    adminAccent: Color(0xFF059669),
  );

  static const DoctorCarePalette dark = DoctorCarePalette(
    isDark: true,
    background: Color(0xFF091410),
    backgroundTop: Color(0xFF0A1713),
    backgroundMid: Color(0xFF0E201A),
    backgroundBottom: Color(0xFF081410),
    orbPrimary: Color(0x4D10B981),
    orbSecondary: Color(0x3D059669),
    orbAccent: Color(0x3334D399),
    cardSurface: Color(0xD912241E),
    cardBorder: Color(0x2B34D399),
    ink: Color(0xFFECFDF5),
    muted: Color(0xFF9BB8AD),
    primary: Color(0xFF10B981),
    onPrimary: Color(0xFF032319),
    tint: Color(0x2E10B981),
    bannerInk: Color(0xFFA7F3D0),
    disabled: Color(0xFF192E27),
    segmentTrack: Color(0xB3142620),
    segmentSelected: Color(0xE61E3930),
    danger: Color(0xFFF87171),
    success: Color(0xFF34D399),
    glassTint: Color(0x8C141923),
    glassBackdropBase: Color(0x4D0B1713),
    glassFallbackTint: Color(0xE6141923),
    glassBorder: Color(0x3DFFFFFF),
    glassTopHighlight: Color(0x66FFFFFF),
    glassSheenTop: Color(0x24FFFFFF),
    glassShadow: Color(0x80000000),
    glassActivePillBg: Color(0x3310B981),
    glassActivePillBorder: Color(0x5234D399),
    glassActiveContent: Color(0xFF6EE7B7),
    glassInactiveContent: Color(0xFFB3C9C0),
    adminBgTop: Color(0xFF091612),
    adminBgMid: Color(0xFF0D201A),
    adminBgBottom: Color(0xFF081410),
    adminCardSurface: Color(0xD912241E),
    adminGlassBorder: Color(0x3334D399),
    adminInk: Color(0xFFECFDF5),
    adminMuted: Color(0xFF9BB8AD),
    adminAccent: Color(0xFF34D399),
  );

  @override
  DoctorCarePalette copyWith({bool? isDark}) => this;

  @override
  DoctorCarePalette lerp(ThemeExtension<DoctorCarePalette>? other, double t) {
    if (other is! DoctorCarePalette) return this;
    return t < 0.5 ? this : other;
  }
}

class DoctorCareTheme {
  const DoctorCareTheme._();

  static const String displayFontFamily = 'PlusJakartaSans';
  static const String bodyFontFamily = 'Inter';

  static DoctorCarePalette paletteOf(BuildContext context) {
    return Theme.of(context).extension<DoctorCarePalette>() ??
        DoctorCarePalette.light;
  }

  static TextTheme _buildTextTheme(DoctorCarePalette palette) {
    return TextTheme(
      headlineLarge: TextStyle(
        fontFamily: displayFontFamily,
        fontWeight: FontWeight.w700,
        fontSize: 28,
        height: 34 / 28,
        letterSpacing: -0.5,
        color: palette.ink,
      ),
      headlineMedium: TextStyle(
        fontFamily: displayFontFamily,
        fontWeight: FontWeight.w700,
        fontSize: 22,
        height: 28 / 22,
        color: palette.ink,
      ),
      titleLarge: TextStyle(
        fontFamily: displayFontFamily,
        fontWeight: FontWeight.w700,
        fontSize: 20,
        height: 26 / 20,
        color: palette.ink,
      ),
      titleMedium: TextStyle(
        fontFamily: displayFontFamily,
        fontWeight: FontWeight.w600,
        fontSize: 16,
        height: 22 / 16,
        color: palette.ink,
      ),
      titleSmall: TextStyle(
        fontFamily: displayFontFamily,
        fontWeight: FontWeight.w600,
        fontSize: 14,
        height: 20 / 14,
        color: palette.ink,
      ),
      bodyLarge: TextStyle(
        fontFamily: bodyFontFamily,
        fontWeight: FontWeight.w400,
        fontSize: 15,
        height: 22 / 15,
        color: palette.ink,
      ),
      bodyMedium: TextStyle(
        fontFamily: bodyFontFamily,
        fontWeight: FontWeight.w400,
        fontSize: 14,
        height: 20 / 14,
        color: palette.ink,
      ),
      bodySmall: TextStyle(
        fontFamily: bodyFontFamily,
        fontWeight: FontWeight.w400,
        fontSize: 12,
        height: 16 / 12,
        color: palette.muted,
      ),
      labelLarge: TextStyle(
        fontFamily: bodyFontFamily,
        fontWeight: FontWeight.w600,
        fontSize: 14,
        height: 20 / 14,
        color: palette.ink,
      ),
      labelMedium: TextStyle(
        fontFamily: bodyFontFamily,
        fontWeight: FontWeight.w600,
        fontSize: 12,
        height: 16 / 12,
        color: palette.muted,
      ),
      labelSmall: TextStyle(
        fontFamily: bodyFontFamily,
        fontWeight: FontWeight.w500,
        fontSize: 11,
        height: 14 / 11,
        color: palette.muted,
      ),
    );
  }

  static ThemeData light() {
    const palette = DoctorCarePalette.light;
    final colorScheme = ColorScheme.light(
      primary: palette.primary,
      onPrimary: Colors.white,
      primaryContainer: palette.tint,
      onPrimaryContainer: palette.bannerInk,
      secondary: DoctorCareColors.adminEmeraldBright,
      onSecondary: Colors.white,
      secondaryContainer: const Color(0xFFD1FAE5),
      onSecondaryContainer: const Color(0xFF064E3B),
      surface: Colors.white,
      onSurface: palette.ink,
      surfaceContainerHighest: palette.disabled,
      onSurfaceVariant: palette.muted,
      outline: palette.cardBorder,
      error: DoctorCareColors.dangerRed,
      onError: Colors.white,
    );
    return _buildThemeData(palette, colorScheme);
  }

  static ThemeData dark() {
    const palette = DoctorCarePalette.dark;
    final colorScheme = ColorScheme.dark(
      primary: palette.primary,
      onPrimary: palette.onPrimary,
      primaryContainer: palette.tint,
      onPrimaryContainer: palette.bannerInk,
      secondary: palette.adminAccent,
      onSecondary: const Color(0xFF032319),
      secondaryContainer: const Color(0xFF133327),
      onSecondaryContainer: const Color(0xFFA7F3D0),
      surface: const Color(0xFF10221C),
      onSurface: palette.ink,
      surfaceContainerHighest: palette.disabled,
      onSurfaceVariant: palette.muted,
      outline: palette.cardBorder,
      error: palette.danger,
      onError: const Color(0xFF2B0909),
    );
    return _buildThemeData(palette, colorScheme);
  }

  static ThemeData _buildThemeData(
    DoctorCarePalette palette,
    ColorScheme colorScheme,
  ) {
    final textTheme = _buildTextTheme(palette);
    return ThemeData(
      useMaterial3: true,
      brightness: palette.isDark ? Brightness.dark : Brightness.light,
      colorScheme: colorScheme,
      scaffoldBackgroundColor: palette.background,
      fontFamily: bodyFontFamily,
      textTheme: textTheme,
      extensions: [palette],
      dialogTheme: DialogThemeData(
        backgroundColor: colorScheme.surface,
        surfaceTintColor: Colors.transparent,
        titleTextStyle: textTheme.titleLarge,
        contentTextStyle: textTheme.bodyMedium,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(20),
          side: BorderSide(color: palette.cardBorder),
        ),
      ),
      bottomSheetTheme: BottomSheetThemeData(
        backgroundColor: colorScheme.surface,
        surfaceTintColor: Colors.transparent,
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
        ),
      ),
      popupMenuTheme: PopupMenuThemeData(
        color: colorScheme.surface,
        surfaceTintColor: Colors.transparent,
        textStyle: textTheme.bodyMedium,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(14),
          side: BorderSide(color: palette.cardBorder),
        ),
      ),
      datePickerTheme: DatePickerThemeData(
        backgroundColor: colorScheme.surface,
        surfaceTintColor: Colors.transparent,
      ),
      timePickerTheme: TimePickerThemeData(
        backgroundColor: colorScheme.surface,
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: palette.cardSurface,
        hintStyle: TextStyle(color: palette.muted),
        labelStyle: TextStyle(color: palette.muted),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: palette.cardBorder),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: palette.cardBorder),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: palette.primary, width: 1.6),
        ),
      ),
    );
  }
}
