import 'dart:io';

import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:open_filex/open_filex.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class AttachmentsScreen extends StatefulWidget {
  final String transactionId;

  const AttachmentsScreen({super.key, required this.transactionId});

  @override
  State<AttachmentsScreen> createState() => _AttachmentsScreenState();
}

class _AttachmentsScreenState extends State<AttachmentsScreen> {
  bool _loading = true;
  String? _error;
  List<Map<String, dynamic>> _items = [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<List<Map<String, dynamic>>>(
        '/transactions/${widget.transactionId}/attachments');
      setState(() {
        _items = data ?? <Map<String, dynamic>>[];
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _pick() async {
    final result = await FilePicker.platform.pickFiles(
      allowMultiple: true,
      type: FileType.custom,
      allowedExtensions: ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'png', 'jpg', 'jpeg'],
    );
    if (result == null) return;
    final files = result.files.where((f) => f.path != null).map((f) => File(f.path!)).toList();
    if (files.isEmpty) return;
    try {
      await apiClient.upload('/transactions/${widget.transactionId}/attachments', files);
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _open(Map<String, dynamic> item) async {
    try {
      final name = str(item, 'originalName');
      final path = await apiClient.download(str(item, 'downloadUrl'), name);
      await OpenFilex.open(path);
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _delete(String id) async {
    try {
      await apiClient.delete('/attachments/$id');
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Anexos',
      floatingActionButton: FloatingActionButton(
        onPressed: _pick,
        child: const Icon(Icons.attach_file),
      ),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text(
              'PDF, DOC/DOCX, XLS/XLSX, PNG e JPG. Até 10 MB por arquivo.',
            ),
            const SizedBox(height: 12),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_items.isEmpty)
              const EmptyView('Nenhum anexo', 'Importe um comprovante ou documento.')
            else
              ..._items.map((item) => Card(
                    child: ListTile(
                      leading: const Icon(Icons.description),
                      title: Text(str(item, 'originalName')),
                      subtitle: Text('${(item['size'] ?? 0)} bytes'),
                      trailing: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          IconButton(icon: const Icon(Icons.download), onPressed: () => _open(item)),
                          IconButton(
                            icon: const Icon(Icons.delete_outline),
                            onPressed: () => _delete(str(item, 'id')),
                          ),
                        ],
                      ),
                    ),
                  )),
          ],
        ),
      ),
    );
  }
}
