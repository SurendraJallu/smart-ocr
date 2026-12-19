import 'dart:convert';
import 'dart:io';
import 'package:material_ui/material_ui.dart';
import 'package:http/http.dart' as http;
import 'package:image_picker/image_picker.dart';

const apiBaseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: 'http://10.0.2.2:8081');

void main() => runApp(const SmartOcrApp());

class SmartOcrApp extends StatelessWidget {
  const SmartOcrApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'Smart OCR',
    theme: ThemeData(colorSchemeSeed: Colors.indigo, useMaterial3: true),
    home: const OcrHomePage(),
  );
}

class OcrHomePage extends StatefulWidget {
  const OcrHomePage({super.key});
  @override
  State<OcrHomePage> createState() => _OcrHomePageState();
}

class _OcrHomePageState extends State<OcrHomePage> {
  final ImagePicker _picker = ImagePicker();
  XFile? _image;
  String _result = 'Choose an image to extract its text.';
  bool _busy = false;

  Future<void> _pick(ImageSource source) async {
    final picked = await _picker.pickImage(source: source, imageQuality: 95);
    if (picked != null && mounted) {
      setState(() { _image = picked; _result = 'Image selected. Tap Recognize text.'; });
    }
  }

  Future<void> _recognize() async {
    final image = _image;
    if (image == null || _busy) return;
    setState(() { _busy = true; _result = 'Uploading image and recognizing text…'; });
    try {
      final request = http.MultipartRequest('POST', Uri.parse('$apiBaseUrl/api/v1/ocr/recognize'))
        ..files.add(await http.MultipartFile.fromPath('image', image.path));
      final streamed = await request.send().timeout(const Duration(minutes: 3));
      final response = await http.Response.fromStream(streamed);
      final payload = jsonDecode(response.body) as Map<String, dynamic>;
      if (response.statusCode < 200 || response.statusCode >= 300) {
        throw HttpException(payload['message']?.toString() ??
            payload['detail']?.toString() ??
            'OCR request failed (' + response.statusCode.toString() + ')');
      }
      setState(() => _result = payload['text']?.toString() ?? 'No text detected.');
    } catch (error) {
      setState(() => _result = 'Unable to recognize image: $error');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Smart OCR')),
    body: ListView(
      padding: const EdgeInsets.all(16),
      children: [
        if (_image != null)
          ClipRRect(borderRadius: BorderRadius.circular(12),
            child: Image.file(File(_image!.path), height: 240, fit: BoxFit.contain))
        else
          Container(height: 180, alignment: Alignment.center,
            decoration: BoxDecoration(color: Theme.of(context).colorScheme.surfaceContainerHighest,
              borderRadius: BorderRadius.circular(12)),
            child: const Icon(Icons.document_scanner_outlined, size: 64)),
        const SizedBox(height: 16),
        Wrap(spacing: 12, runSpacing: 12, children: [
          OutlinedButton.icon(onPressed: _busy ? null : () => _pick(ImageSource.gallery),
            icon: const Icon(Icons.photo_library_outlined), label: const Text('Gallery')),
          OutlinedButton.icon(onPressed: _busy ? null : () => _pick(ImageSource.camera),
            icon: const Icon(Icons.camera_alt_outlined), label: const Text('Camera')),
          FilledButton.icon(onPressed: _busy || _image == null ? null : _recognize,
            icon: _busy ? const SizedBox(width:16,height:16,child:CircularProgressIndicator(strokeWidth:2))
              : const Icon(Icons.text_snippet_outlined),
            label: const Text('Recognize text')),
        ]),
        const SizedBox(height: 24),
        Text('Recognized text', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 8),
        SelectableText(_result),
      ],
    ),
  );
}
