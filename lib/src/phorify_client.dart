import 'package:flutter/services.dart';

import 'phorify_mode.dart';
import 'models.dart';

class PhorifyClient {
  PhorifyClient({
    required this.mode,
    required this.apiKey,
    MethodChannel? channel,
  }) : _channel = channel ?? const MethodChannel('com.phorify/sdk');

  final PhorifyMode mode;
  final String apiKey;
  final MethodChannel _channel;

  Future<SaasQuota> getQuota() async {
    try {
      final raw = await _channel.invokeMethod<Map<Object?, Object?>>('getQuota', {
        'mode': mode.name,
        'apiKey': apiKey,
      });
      return SaasQuota.fromMap(raw!);
    } on PlatformException catch (e) {
      throw PhorifyException(e.code, e.message ?? e.code);
    }
  }

  Future<SaasVerificationResult> verifyDeviceNumber({String? externalRef}) {
    return _invokeVerify('verifyDeviceNumber', {
      'mode': mode.name,
      'apiKey': apiKey,
      if (externalRef != null) 'externalRef': externalRef,
    });
  }

  Future<SaasVerificationResult> verifyPhoneNumber(String phoneNumber, {String? externalRef}) {
    return _invokeVerify('verifyPhoneNumber', {
      'mode': mode.name,
      'apiKey': apiKey,
      'phoneNumber': phoneNumber,
      if (externalRef != null) 'externalRef': externalRef,
    });
  }

  Future<SaasVerificationResult> completeSession(String sessionId) {
    return _invokeVerify('completeSession', {
      'mode': mode.name,
      'apiKey': apiKey,
      'sessionId': sessionId,
    });
  }

  Future<SaasVerificationResult> _invokeVerify(
    String method,
    Map<String, Object?> args,
  ) async {
    try {
      final raw =
          await _channel.invokeMethod<Map<Object?, Object?>>(method, args);
      final map = raw!;
      if (map['ok'] == true) {
        return SaasVerificationVerified(
          sessionId: map['sessionId']! as String,
          phoneNumber: map['phoneNumber']! as String,
          carrier: map['carrier'] as String?,
          proofToken: map['proofToken']! as String,
          creditsRemaining: (map['creditsRemaining']! as num).toDouble(),
        );
      }
      return SaasVerificationFailed(
        errorCode: map['errorCode']! as String,
        message: map['message']! as String,
        httpStatus: map['httpStatus'] as int?,
      );
    } on PlatformException catch (e) {
      throw PhorifyException(e.code, e.message ?? e.code);
    }
  }
}
