import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../app/app_state.dart';

class LicensesPage extends StatefulWidget {
  const LicensesPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  State<LicensesPage> createState() => _LicensesPageState();
}

class _LicensesPageState extends State<LicensesPage> {
  String _selectedAsset = 'assets/licenses/THIRD_PARTY_NOTICES.md';
  String _content = 'Loading…';

  static const _docs = <String, String>{
    'Third-Party Notices': 'assets/licenses/THIRD_PARTY_NOTICES.md',
    'Mornye Attribution': 'assets/licenses/MORNYE_NOTICE.txt',
    'libmpv Source': 'assets/licenses/LIBMPV_SOURCE.txt',
    'NOTICE': 'NOTICE',
    'GPL-3.0': 'assets/licenses/GPL-3.0.txt',
    'LGPL-3.0': 'assets/licenses/LGPL-3.0.txt',
    'LGPL-2.1': 'assets/licenses/LGPL-2.1.txt',
    'media_kit (MIT)': 'assets/licenses/MEDIA_KIT_LICENSE.txt',
    'Google Sans Flex (OFL)': 'assets/licenses/GOOGLE_SANS_FLEX_OFL.txt',
  };

  @override
  void initState() {
    super.initState();
    _load(_selectedAsset);
  }

  Future<void> _load(String path) async {
    try {
      final text = await rootBundle.loadString(path);
      if (mounted) {
        setState(() {
          _selectedAsset = path;
          _content = text;
        });
      }
    } catch (e) {
      if (mounted) setState(() => _content = 'Could not load $path: $e');
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Padding(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              IconButton(
                onPressed: () => widget.appState.navigate(NavDestination.settings),
                icon: const Icon(Icons.arrow_back_rounded),
              ),
              const SizedBox(width: 6),
              Text('Licenses & Attribution', style: Theme.of(context).textTheme.headlineMedium),
            ],
          ),
          const SizedBox(height: 12),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final entry in _docs.entries)
                ChoiceChip(
                  label: Text(entry.key),
                  selected: _selectedAsset == entry.value,
                  onSelected: (_) => _load(entry.value),
                ),
            ],
          ),
          const SizedBox(height: 14),
          Expanded(
            child: Container(
              width: double.infinity,
              padding: const EdgeInsets.all(18),
              decoration: BoxDecoration(
                color: scheme.surfaceContainer,
                borderRadius: BorderRadius.circular(20),
              ),
              child: SingleChildScrollView(
                child: SelectableText(
                  _content,
                  style: const TextStyle(fontSize: 12.5, height: 1.5),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
