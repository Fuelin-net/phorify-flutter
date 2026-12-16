class SaasQuota {
  final String tenantId;
  final String tenantName;
  final double creditsBalance;
  final int rateLimitRpm;
  final int totalVerified;

  const SaasQuota({
    required this.tenantId,
    required this.tenantName,
    required this.creditsBalance,
    required this.rateLimitRpm,
    required this.totalVerified,
  });

  factory SaasQuota.fromMap(Map<Object?, Object?> map) => SaasQuota(
        tenantId: map['tenantId']! as String,
        tenantName: map['tenantName']! as String,
        creditsBalance: (map['creditsBalance']! as num).toDouble(),
        rateLimitRpm: map['rateLimitRpm']! as int,
        totalVerified: map['totalVerified']! as int,
      );
}

sealed class SaasVerificationResult {
  const SaasVerificationResult();
}

class SaasVerificationVerified extends SaasVerificationResult {
  final String sessionId;
  final String phoneNumber;
  final String? carrier;
  final String proofToken;
  final double creditsRemaining;

  const SaasVerificationVerified({
    required this.sessionId,
    required this.phoneNumber,
    required this.carrier,
    required this.proofToken,
    required this.creditsRemaining,
  });

  @override
  String toString() =>
      'verified session=$sessionId phone=$phoneNumber carrier=${carrier ?? "-"} credits=$creditsRemaining';
}

class SaasVerificationFailed extends SaasVerificationResult {
  final String errorCode;
  final String message;
  final int? httpStatus;

  const SaasVerificationFailed({
    required this.errorCode,
    required this.message,
    this.httpStatus,
  });

  @override
  String toString() =>
      'failed $errorCode${httpStatus == null ? "" : " ($httpStatus)"}: $message';
}

class PhorifyException implements Exception {
  final String code;
  final String message;

  PhorifyException(this.code, this.message);

  @override
  String toString() => 'PhorifyException($code: $message)';
}
