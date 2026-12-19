import 'dart:math' as math;

/// Utilitários monetários — NUNCA usar double para valores financeiros.
/// Valores trafegam como strings decimais e são convertidos para centavos BigInt.
class Money {
  static final RegExp _pattern = RegExp(r'^-?\d+(?:\.\d{1,2})?$');

  static BigInt toCents(String value) {
    final raw = value.trim();
    if (!_pattern.hasMatch(raw)) {
      throw FormatException('Valor monetário inválido: $value');
    }
    final negative = raw.startsWith('-');
    final unsigned = negative ? raw.substring(1) : raw;
    final parts = unsigned.split('.');
    final integer = BigInt.parse(parts[0]);
    final fraction = parts.length > 1 ? parts[1].padRight(2, '0') : '00';
    final cents = integer * BigInt.from(100) + BigInt.parse(fraction);
    return negative ? -cents : cents;
  }

  static String fromCents(BigInt cents) {
    final negative = cents < BigInt.zero;
    final absolute = negative ? -cents : cents;
    final integer = absolute ~/ BigInt.from(100);
    final fraction = (absolute % BigInt.from(100)).toString().padLeft(2, '0');
    return '${negative ? '-' : ''}$integer.$fraction';
  }

  static String add(String a, String b) => fromCents(toCents(a) + toCents(b));

  static String subtract(String a, String b) => fromCents(toCents(a) - toCents(b));

  static int compare(String a, String b) => toCents(a).compareTo(toCents(b));

  static bool isPositive(String a) => toCents(a) > BigInt.zero;

  /// Formata BRL sem conversão para double (evita erro binário e overflow).
  static String formatBRL(String value, {bool showSign = false}) {
    final cents = toCents(value);
    final negative = cents < BigInt.zero;
    final absolute = negative ? -cents : cents;
    final integer = (absolute ~/ BigInt.from(100)).toString();
    final fraction = (absolute % BigInt.from(100)).toString().padLeft(2, '0');
    final grouped = _groupThousands(integer);
    final sign = negative ? '-' : showSign ? '+' : '';
    return '${sign}R\$ $grouped,$fraction';
  }

  static String formatBRLCents(BigInt cents) => formatBRL(fromCents(cents));

  static String _groupThousands(String digits) {
    final buffer = StringBuffer();
    final length = digits.length;
    for (var i = 0; i < length; i++) {
      if (i > 0 && (length - i) % 3 == 0) buffer.write('.');
      buffer.write(digits[i]);
    }
    return buffer.toString();
  }

  /// Normaliza entrada do usuário: aceita vírgula ou ponto como separador.
  static String normalizeInput(String input) {
    final cleaned = input.replaceAll(RegExp(r'[^\d,.\-]'), '').replaceAll(',', '.');
    final negative = cleaned.startsWith('-');
    final withoutSign = negative ? cleaned.substring(1) : cleaned;
    final parts = withoutSign.split('.');
    final integer = parts.isEmpty ? '0' : parts[0];
    final fraction = parts.length > 1 ? parts[1].substring(0, math.min(2, parts[1].length)) : '';
    final candidate = '${negative ? '-' : ''}${integer.isEmpty ? '0' : integer}'
        '${fraction.isEmpty ? '' : '.$fraction'}';
    return fromCents(toCents(candidate));
  }
}
