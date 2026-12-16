import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:phorify_flutter/phorify.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  const channel = MethodChannel('com.phorify/sdk');
  final log = <MethodCall>[];

  setUp(() {
    log.clear();
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
      log.add(call);
      switch (call.method) {
        case 'getQuota':
          return {
            'tenantId': 't1',
            'tenantName': 'Acme',
            'creditsBalance': 9,
            'rateLimitRpm': 60,
            'totalVerified': 3,
          };
        case 'verifyDeviceNumber':
          return {
            'ok': true,
            'sessionId': 's1',
            'phoneNumber': '01012345678',
            'carrier': 'VODAFONE',
            'proofToken': 'pt',
            'creditsRemaining': 8,
          };
        case 'completeSession':
          return {
            'ok': false,
            'errorCode': 'verification_failed',
            'message': 'no sim',
            'httpStatus': 200,
          };
        case 'verifyPhoneNumber':
          return {
            'ok': false,
            'errorCode': 'PHONE_NOT_ON_DEVICE',
            'message': 'verification failed',
            'httpStatus': 200,
          };
        default:
          return null;
      }
    });
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  test('getQuota maps camelCase fields', () async {
    final client = PhorifyClient(
      mode: PhorifyMode.development,
      apiKey: 'fk_pub_x',
    );
    final q = await client.getQuota();
    expect(q.creditsBalance, 9);
    expect(log.single.method, 'getQuota');
  });

  test('verifyDeviceNumber returns Verified', () async {
    final client = PhorifyClient(
      mode: PhorifyMode.development,
      apiKey: 'fk_pub_x',
    );
    final r = await client.verifyDeviceNumber(externalRef: 'user-1');
    expect(r, isA<SaasVerificationVerified>());
    final ok = r as SaasVerificationVerified;
    expect(ok.proofToken, 'pt');
  });

  test('verifyPhoneNumber sends the entered number and maps not-on-device', () async {
    final client = PhorifyClient(
      mode: PhorifyMode.development,
      apiKey: 'fk_pub_x',
    );
    final r = await client.verifyPhoneNumber('01012345678');
    final call = log.single;
    expect(call.method, 'verifyPhoneNumber');
    expect((call.arguments as Map)['phoneNumber'], '01012345678');
    expect(r, isA<SaasVerificationFailed>());
    expect((r as SaasVerificationFailed).errorCode, 'PHONE_NOT_ON_DEVICE');
  });

  test('completeSession maps Failed', () async {
    final client = PhorifyClient(
      mode: PhorifyMode.development,
      apiKey: 'fk_pub_x',
    );
    final r = await client.completeSession('s1');
    expect(r, isA<SaasVerificationFailed>());
    expect((r as SaasVerificationFailed).errorCode, 'verification_failed');
  });

  test('PlatformException unsupported_platform becomes PhorifyException',
      () async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
      throw PlatformException(
        code: 'unsupported_platform',
        message: 'Phorify is not available on this platform',
      );
    });
    final client = PhorifyClient(
      mode: PhorifyMode.development,
      apiKey: 'fk_pub_x',
    );
    expect(
      () => client.getQuota(),
      throwsA(
        isA<PhorifyException>().having(
          (e) => e.code,
          'code',
          'unsupported_platform',
        ),
      ),
    );
  });
}
