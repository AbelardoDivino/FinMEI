/// Datas em pt-BR. Competências são tratadas em UTC para não mudar de dia por fuso.
class DateBR {
  static String formatDate(String isoDate) {
    if (isoDate.length < 10) return '—';
    final parts = isoDate.substring(0, 10).split('-');
    if (parts.length != 3) return '—';
    return '${parts[2]}/${parts[1]}/${parts[0]}';
  }

  static String formatDateTime(String isoDateTime) {
    final date = DateTime.tryParse(isoDateTime)?.toUtc();
    if (date == null) return '—';
    final two = (int n) => n.toString().padLeft(2, '0');
    return '${two(date.day)}/${two(date.month)}/${date.year} '
        '${two(date.hour)}:${two(date.minute)}';
  }

  static String todayISO() => DateTime.now().toUtc().toIso8601String().substring(0, 10);

  static String addDays(String isoDate, int days) {
    final date = DateTime.parse('${isoDate}T00:00:00Z');
    return date.add(Duration(days: days)).toIso8601String().substring(0, 10);
  }

  static int daysBetween(String start, String end) {
    final a = DateTime.parse('${start}T00:00:00Z');
    final b = DateTime.parse('${end}T00:00:00Z');
    return b.difference(a).inDays;
  }

  static const months = [
    'janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho',
    'julho', 'agosto', 'setembro', 'outubro', 'novembro', 'dezembro',
  ];

  static String monthLabel(int year, int month) => '${months[month - 1]} de $year';
}
