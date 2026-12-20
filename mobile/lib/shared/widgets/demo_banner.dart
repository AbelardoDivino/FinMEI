import 'package:flutter/material.dart';

import '../../core/theme/app_theme.dart';

/// Aviso obrigatório: dados fictícios nunca são apresentados como reais.
class DemoBanner extends StatelessWidget {
  const DemoBanner({super.key});

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      color: AppTheme.warningSoft,
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      child: Text(
        'Modo demonstração · dados fictícios, não representam saldo ou imposto real.',
        textAlign: TextAlign.center,
        style: const TextStyle(
          fontSize: 12,
          color: AppTheme.warning,
          fontWeight: FontWeight.w600,
        ),
      ),
    );
  }
}
