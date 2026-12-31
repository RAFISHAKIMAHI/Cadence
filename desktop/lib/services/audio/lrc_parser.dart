import 'package:flutter/foundation.dart';

@immutable
class LrcLine {
  const LrcLine({required this.timestamp, required this.text});
  final Duration timestamp;
  final String text;
}

class LrcParser {
  static final _tagPattern = RegExp(r'\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\]');

  static List<LrcLine> parse(String raw) {
    final lines = <LrcLine>[];
    for (final rawLine in raw.split(RegExp(r'\r?\n'))) {
      final matches = _tagPattern.allMatches(rawLine).toList();
      if (matches.isEmpty) continue;
      final text = rawLine.replaceAll(_tagPattern, '').trim();
      for (final m in matches) {
        final min = int.tryParse(m.group(1) ?? '0') ?? 0;
        final sec = int.tryParse(m.group(2) ?? '0') ?? 0;
        final fracStr = m.group(3) ?? '0';
        final fracMs = fracStr.length == 1
            ? int.parse(fracStr) * 100
            : fracStr.length == 2
                ? int.parse(fracStr) * 10
                : int.parse(fracStr.substring(0, 3));
        final ts = Duration(minutes: min, seconds: sec, milliseconds: fracMs);
        lines.add(LrcLine(timestamp: ts, text: text.isEmpty ? '♪' : text));
      }
    }
    lines.sort((a, b) => a.timestamp.compareTo(b.timestamp));
    return lines;
  }

  static int activeIndex(List<LrcLine> lines, Duration position) {
    if (lines.isEmpty) return -1;
    var low = 0;
    var high = lines.length - 1;
    var result = -1;
    while (low <= high) {
      final mid = (low + high) >> 1;
      if (lines[mid].timestamp <= position) {
        result = mid;
        low = mid + 1;
      } else {
        high = mid - 1;
      }
    }
    return result;
  }
}
