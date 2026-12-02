import 'package:flutter/material.dart';

import '../theme/doctor_care_theme.dart';

class DoctorAvatar extends StatelessWidget {
  const DoctorAvatar({
    super.key,
    required this.name,
    required this.avatarUrl,
    this.size = 56,
    this.containerColor,
    this.contentColor,
    this.showStatusDot = false,
    this.isOnline = false,
  });

  final String name;
  final String avatarUrl;
  final double size;
  final Color? containerColor;
  final Color? contentColor;
  final bool showStatusDot;
  final bool isOnline;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final bgColor = containerColor ?? palette.tint;
    final fgColor = contentColor ?? palette.glassActiveContent;
    final trimmed = name.trim();
    final initial = trimmed.isNotEmpty ? trimmed[0].toUpperCase() : 'D';
    final cleanUrl = avatarUrl.trim();

    return SizedBox(
      width: size,
      height: size,
      child: Stack(
        clipBehavior: Clip.none,
        children: [
          Container(
            width: size,
            height: size,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: bgColor,
            ),
            clipBehavior: Clip.antiAlias,
            alignment: Alignment.center,
            child: cleanUrl.isNotEmpty
                ? Image.network(
                    cleanUrl,
                    width: size,
                    height: size,
                    fit: BoxFit.cover,
                    errorBuilder: (_, _, _) => _InitialText(
                      initial: initial,
                      size: size,
                      color: fgColor,
                    ),
                  )
                : _InitialText(
                    initial: initial,
                    size: size,
                    color: fgColor,
                  ),
          ),
          if (showStatusDot)
            Positioned(
              right: 1,
              bottom: 1,
              child: Container(
                width: 14,
                height: 14,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: isOnline
                      ? DoctorCareColors.successGreen
                      : const Color(0xFF9CA3AF),
                  border: Border.all(
                    color: palette.isDark ? palette.background : Colors.white,
                    width: 2,
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _InitialText extends StatelessWidget {
  const _InitialText({
    required this.initial,
    required this.size,
    required this.color,
  });

  final String initial;
  final double size;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Text(
      initial,
      style: TextStyle(
        color: color,
        fontSize: size * 0.36,
        fontWeight: FontWeight.w700,
        fontFamily: DoctorCareTheme.displayFontFamily,
      ),
    );
  }
}
