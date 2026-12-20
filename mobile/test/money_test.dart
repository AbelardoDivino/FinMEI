import 'package:flutter_test/flutter_test.dart';
import 'package:finmei_mobile/core/utils/money.dart';

void main() {
  group('Money (precisão decimal)', () {
    test('converte e formata sem ponto flutuante', () {
      expect(Money.toCents('1234.56'), BigInt.from(123456));
      expect(Money.fromCents(BigInt.from(-1)), '-0.01');
      expect(Money.add('0.10', '0.20'), '0.30');
      expect(Money.subtract('1000.00', '0.01'), '999.99');
      expect(Money.formatBRL('1234.56'), 'R\$ 1.234,56');
      expect(Money.formatBRL('-50.10'), '-R\$ 50,10');
    });

    test('rejeita mais de duas casas decimais', () {
      expect(() => Money.toCents('1.234'), throwsFormatException);
    });
  });
}
