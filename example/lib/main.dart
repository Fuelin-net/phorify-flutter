import 'package:material_ui/material_ui.dart';
import 'package:phorify_flutter/phorify.dart';
import 'package:permission_handler/permission_handler.dart';

const _modeName = String.fromEnvironment('PHORIFY_MODE');
const _publishableKey = String.fromEnvironment('PHORIFY_PUBLISHABLE_KEY');

void main() {
  if (_modeName.isEmpty || _publishableKey.isEmpty) {
    throw StateError('Build with --dart-define=PHORIFY_MODE=development|live --dart-define=PHORIFY_PUBLISHABLE_KEY=...');
  }
  runApp(const MaterialApp(home: DemoPage()));
}

class DemoPage extends StatefulWidget {
  const DemoPage({super.key});

  @override
  State<DemoPage> createState() => _DemoPageState();
}

class _DemoPageState extends State<DemoPage> {
  final _phone = TextEditingController();
  bool _busy = false;
  String _out = '';

  @override
  void dispose() {
    _phone.dispose();
    super.dispose();
  }

  Future<void> _verify() async {
    final phone = _phone.text.trim();
    if (phone.isEmpty) {
      setState(() => _out = 'Enter a phone number.');
      return;
    }

    setState(() {
      _busy = true;
      _out = 'Checking the SIMs on this device…';
    });

    try {
      final granted = await Permission.phone.request().isGranted;
      if (!granted) {
        setState(() => _out = 'Phone permission is required to read the SIMs.');
        return;
      }

      final client = PhorifyClient(
        mode: _modeName == 'live' ? PhorifyMode.live : PhorifyMode.development,
        apiKey: _publishableKey,
      );
      final result = await client.verifyPhoneNumber(phone, externalRef: 'flutter-demo');
      setState(() => _out = switch (result) {
            SaasVerificationVerified(:final phoneNumber, :final carrier) =>
              'Number verified: $phoneNumber${carrier == null ? '' : ' ($carrier)'}',
            SaasVerificationFailed(:final message) => 'Not verified: $message',
          });
    } catch (e) {
      setState(() => _out = e.toString());
    } finally {
      setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Phorify demo')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          TextField(
            controller: _phone,
            keyboardType: TextInputType.phone,
            decoration: const InputDecoration(labelText: 'Phone number', hintText: '01XXXXXXXXX'),
          ),
          const SizedBox(height: 12),
          FilledButton(
            onPressed: _busy ? null : _verify,
            child: Text(_busy ? 'Checking…' : 'Verify'),
          ),
          const SizedBox(height: 12),
          Text(_out, style: Theme.of(context).textTheme.titleMedium),
        ],
      ),
    );
  }
}
