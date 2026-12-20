import 'package:flutter/material.dart';

/// Tokens visuais alinhados ao painel Web (identidade provisória "FinMEI").
class AppTheme {
  static const seed = Color(0xFF0B6E62);
  static const surface = Color(0xFFFFFFFF);
  static const background = Color(0xFFF4F7F7);
  static const textMuted = Color(0xFF54666F);
  static const border = Color(0xFFD7E0E2);
  static const warning = Color(0xFF8A5300);
  static const warningSoft = Color(0xFFFDF1DE);
  static const success = Color(0xFF156B43);
  static const danger = Color(0xFFA8241B);

  static ThemeData get light {
    final scheme = ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.light);

    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: background,
      appBarTheme: AppBarTheme(
        backgroundColor: surface,
        foregroundColor: scheme.onSurface,
        elevation: 0,
        surfaceTintColor: surface,
        titleTextStyle: TextStyle(
          fontSize: 18,
          fontWeight: FontWeight.w700,
          color: scheme.onSurface,
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: surface,
        contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(8),
          borderSide: const BorderSide(color: border),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(8),
          borderSide: const BorderSide(color: border),
        ),
        labelStyle: const TextStyle(color: textMuted),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size.fromHeight(48),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(foregroundColor: scheme.primary),
      ),
      visualDensity: VisualDensity.adaptivePlatformDensity,
    );
  }
}
