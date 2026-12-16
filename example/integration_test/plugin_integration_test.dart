

import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';

import 'package:phorify_flutter/phorify.dart';

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('native plugin is registered on the channel', (tester) async {
    final client = PhorifyClient(mode: PhorifyMode.development, apiKey: 'test');
    try {
      await client.getQuota();
    } on MissingPluginException {
      fail('Native PhorifyPlugin not registered');
    } catch (_) {
      
    }
  });
}
