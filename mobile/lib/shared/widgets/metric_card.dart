import 'package:flutter/material.dart';

import '../../core/theme/app_theme.dart';

/// Cartão de indicador. Quando indisponível, mostra "—" e nunca inventa valor.
class MetricCard extends StatelessWidget {
  final String title;
  final String? value;
  final bool available;
  final String note;
  final bool monetary;

  const MetricCard({
    super.key,
    required this.title,
    this.value,
    this.available = false,
    this.note = 'Requer cálculo no backend.',
    this.monetary = true,
  });

  @override
  Widget build(BuildContext context) {
    final unavailable = !available || value == null;
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: AppTheme.surface,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppTheme.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: const TextStyle(fontSize: 13, color: AppTheme.textMuted, fontWeight: FontWeight.w600),
          ),
          const SizedBox(height: 8),
          Text(
            unavailable ? '—' : value!,
            style: TextStyle(
              fontSize: 22,
              fontWeight: FontWeight.w700,
              color: unavailable ? AppTheme.textMuted : Theme.of(context).colorScheme.onSurface,
              fontFeatures: const [FontFeature.tabularFigures()],
            ),
          ),
          const SizedBox(height: 4),
          Text(
            unavailable ? note : '',
            style: const TextStyle(fontSize: 12, color: AppTheme.textMuted),
          ),
        ],
      ),
    );
  }
}
