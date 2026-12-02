import 'dart:math' as math;
import 'dart:ui';

import 'package:flutter/material.dart';

import '../theme/doctor_care_theme.dart';

/// Multi-layered gradient + ambient radial color mesh so frosted/liquid glass bars
/// stay visibly vibrant both at rest and as content scrolls underneath.
class DoctorCareBackdrop extends StatelessWidget {
  const DoctorCareBackdrop({
    super.key,
    this.isAdminTheme = false,
    required this.child,
  });

  final bool isAdminTheme;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final topColor = isAdminTheme ? palette.adminBgTop : palette.backgroundTop;
    final midColor = isAdminTheme ? palette.adminBgMid : palette.backgroundMid;
    final bottomColor =
        isAdminTheme ? palette.adminBgBottom : palette.backgroundBottom;

    return Stack(
      fit: StackFit.expand,
      children: [
        RepaintBoundary(
          child: CustomPaint(
            painter: _BackdropPainter(
              topColor: topColor,
              midColor: midColor,
              bottomColor: bottomColor,
              orb1: palette.orbPrimary,
              orb2: palette.orbSecondary,
              orb3: palette.orbAccent,
            ),
          ),
        ),
        child,
      ],
    );
  }
}

class _BackdropPainter extends CustomPainter {
  const _BackdropPainter({
    required this.topColor,
    required this.midColor,
    required this.bottomColor,
    required this.orb1,
    required this.orb2,
    required this.orb3,
  });

  final Color topColor;
  final Color midColor;
  final Color bottomColor;
  final Color orb1;
  final Color orb2;
  final Color orb3;

  @override
  void paint(Canvas canvas, Size size) {
    final rect = Offset.zero & size;
    final bgPaint = Paint()
      ..shader = LinearGradient(
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
        colors: [topColor, midColor, bottomColor],
      ).createShader(rect);
    canvas.drawRect(rect, bgPaint);

    final minDim = math.min(size.width, size.height);
    _drawOrb(
      canvas,
      Offset(size.width * 0.88, size.height * 0.14),
      math.max(minDim * 0.72, 1.0),
      orb1,
    );
    _drawOrb(
      canvas,
      Offset(size.width * 0.12, size.height * 0.82),
      math.max(minDim * 0.78, 1.0),
      orb2,
    );
    _drawOrb(
      canvas,
      Offset(size.width * 0.55, size.height * 0.48),
      math.max(minDim * 0.65, 1.0),
      orb3,
    );
  }

  void _drawOrb(Canvas canvas, Offset center, double radius, Color color) {
    final orbRect = Rect.fromCircle(center: center, radius: radius);
    final paint = Paint()
      ..shader = RadialGradient(
        colors: [color, color.withValues(alpha: 0)],
      ).createShader(orbRect);
    canvas.drawCircle(center, radius, paint);
  }

  @override
  bool shouldRepaint(covariant _BackdropPainter oldDelegate) {
    return topColor != oldDelegate.topColor ||
        midColor != oldDelegate.midColor ||
        bottomColor != oldDelegate.bottomColor ||
        orb1 != oldDelegate.orb1 ||
        orb2 != oldDelegate.orb2 ||
        orb3 != oldDelegate.orb3;
  }
}

/// Reusable frosted / liquid glass surface with 20px backdrop blur, translucent tint,
/// subtle light border, soft drop shadow, and top specular highlight.
class LiquidGlassSurface extends StatelessWidget {
  const LiquidGlassSurface({
    super.key,
    required this.child,
    this.borderRadius = 999,
    this.shadowElevation = 8,
    this.constraints,
  });

  final Widget child;
  final double borderRadius;
  final double shadowElevation;
  final BoxConstraints? constraints;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final radius = BorderRadius.circular(borderRadius);

    return Container(
      constraints: constraints,
      decoration: BoxDecoration(
        borderRadius: radius,
        boxShadow: [
          BoxShadow(
            color: palette.glassShadow,
            blurRadius: shadowElevation * 2.2,
            offset: Offset(0, shadowElevation * 0.55),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: radius,
        child: BackdropFilter(
          filter: ImageFilter.blur(sigmaX: 20, sigmaY: 20),
          child: CustomPaint(
            foregroundPainter: _SpecularHighlightPainter(
              borderRadius: borderRadius,
              topHighlight: palette.glassTopHighlight,
            ),
            child: DecoratedBox(
              decoration: BoxDecoration(
                borderRadius: radius,
                color: palette.glassTint,
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [
                    Color.alphaBlend(palette.glassSheenTop, palette.glassTint),
                    palette.glassTint,
                    palette.glassTint,
                  ],
                ),
                border: Border.all(color: palette.glassBorder, width: 1),
              ),
              child: child,
            ),
          ),
        ),
      ),
    );
  }
}

class _SpecularHighlightPainter extends CustomPainter {
  const _SpecularHighlightPainter({
    required this.borderRadius,
    required this.topHighlight,
  });

  final double borderRadius;
  final Color topHighlight;

  @override
  void paint(Canvas canvas, Size size) {
    if (size.isEmpty) return;
    const strokeWidth = 1.25;
    const inset = strokeWidth * 0.85;
    final effectiveRadius = math.min(borderRadius, size.shortestSide / 2);
    final innerRadius = math.max(effectiveRadius - inset, 0.0);
    final rrect = RRect.fromRectAndRadius(
      Rect.fromLTWH(
        inset,
        inset,
        math.max(size.width - inset * 2, 0.0),
        math.max(size.height - inset * 2, 0.0),
      ),
      Radius.circular(innerRadius),
    );
    final endY = math.max(size.height * 0.42, 8.0);
    final paint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = strokeWidth
      ..shader = LinearGradient(
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
        colors: [
          topHighlight,
          topHighlight.withValues(alpha: 0.18),
          Colors.transparent,
        ],
      ).createShader(Rect.fromLTWH(0, 0, size.width, endY));

    canvas.drawRRect(rrect, paint);
  }

  @override
  bool shouldRepaint(covariant _SpecularHighlightPainter oldDelegate) {
    return borderRadius != oldDelegate.borderRadius ||
        topHighlight != oldDelegate.topHighlight;
  }
}

class GlassNavDestination {
  const GlassNavDestination({
    required this.label,
    required this.selectedIcon,
    required this.unselectedIcon,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final IconData selectedIcon;
  final IconData unselectedIcon;
  final bool selected;
  final VoidCallback onTap;
}

class LiquidGlassBottomNavBar extends StatelessWidget {
  const LiquidGlassBottomNavBar({
    super.key,
    required this.destinations,
  });

  final List<GlassNavDestination> destinations;

  @override
  Widget build(BuildContext context) {
    final palette = DoctorCareTheme.paletteOf(context);
    final textTheme = Theme.of(context).textTheme;

    return ConstrainedBox(
      constraints: const BoxConstraints(maxWidth: 420),
      child: LiquidGlassSurface(
        borderRadius: 999,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
          child: Row(
            children: [
              for (int i = 0; i < destinations.length; i++) ...[
                if (i > 0) const SizedBox(width: 6),
                Expanded(
                  child: _GlassNavPill(
                    item: destinations[i],
                    palette: palette,
                    textTheme: textTheme,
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

class _GlassNavPill extends StatelessWidget {
  const _GlassNavPill({
    required this.item,
    required this.palette,
    required this.textTheme,
  });

  final GlassNavDestination item;
  final DoctorCarePalette palette;
  final TextTheme textTheme;

  @override
  Widget build(BuildContext context) {
    final contentTint = item.selected
        ? palette.glassActiveContent
        : palette.glassInactiveContent;

    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: item.onTap,
        borderRadius: BorderRadius.circular(999),
        splashColor: palette.glassActiveContent.withValues(alpha: 0.14),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 220),
          curve: Curves.easeOutCubic,
          constraints: const BoxConstraints(minHeight: 54),
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 7),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(999),
            color: item.selected
                ? palette.glassActivePillBg
                : Colors.transparent,
            border: Border.all(
              color: item.selected
                  ? palette.glassActivePillBorder
                  : Colors.transparent,
              width: 1,
            ),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(
                item.selected ? item.selectedIcon : item.unselectedIcon,
                size: 22,
                color: contentTint,
              ),
              const SizedBox(height: 2),
              Text(
                item.label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: (textTheme.labelSmall ?? const TextStyle()).copyWith(
                  fontSize: 11,
                  fontWeight:
                      item.selected ? FontWeight.w700 : FontWeight.w500,
                  color: contentTint,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class LiquidGlassTopHeader extends StatelessWidget {
  const LiquidGlassTopHeader({
    super.key,
    required this.child,
  });

  final Widget child;

  @override
  Widget build(BuildContext context) {
    return LiquidGlassSurface(
      borderRadius: 999,
      shadowElevation: 12,
      child: Container(
        width: double.infinity,
        constraints: const BoxConstraints(minHeight: 60),
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 10),
        alignment: Alignment.centerLeft,
        child: child,
      ),
    );
  }
}
