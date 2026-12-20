import 'package:flutter_test/flutter_test.dart';
import 'package:finmei_mobile/core/utils/date.dart';

void main() {
  test('formata datas em pt-BR e calcula diferença', () {
    expect(DateBR.formatDate('2026-12-18'), '18/12/2026');
    expect(DateBR.formatDate('invalido'), '—');
    expect(DateBR.daysBetween('2026-12-18', '2026-12-20'), 2);
    expect(DateBR.addDays('2026-12-18', 2), '2026-12-20');
  });
}
