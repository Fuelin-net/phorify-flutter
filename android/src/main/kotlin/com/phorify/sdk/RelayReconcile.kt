package com.phorify.sdk

internal enum class RelayHttpKind {
    SUCCESS_VERIFIED,
    SUCCESS_NOT_VERIFIED,
    ALREADY_FINALIZED,
    CLEAR_CLIENT_ERROR,
    AMBIGUOUS,
}

internal fun classifyRelayResponse(code: Int, status: String?, error: String?): RelayHttpKind {
    if (code in 200..299) {
        return if (status == "verified") RelayHttpKind.SUCCESS_VERIFIED else RelayHttpKind.SUCCESS_NOT_VERIFIED
    }
    if (code == 409 && error == "already_finalized") return RelayHttpKind.ALREADY_FINALIZED
    
    if (code == 0 || code >= 500) return RelayHttpKind.AMBIGUOUS
    if (code in 400..499) return RelayHttpKind.CLEAR_CLIENT_ERROR
    return RelayHttpKind.AMBIGUOUS
}

internal fun verifiedFromSessionFields(
    status: String?,
    sessionId: String?,
    phoneNumber: String?,
    carrier: String?,
    proofToken: String?,
    creditsRemaining: Double,
    simResults: List<SimVerification>,
): SaasVerificationResult.Verified? {
    if (status != "verified") return null
    val id = sessionId?.takeIf { it.isNotEmpty() } ?: return null
    val phone = phoneNumber?.takeIf { it.isNotEmpty() } ?: return null
    val proof = proofToken?.takeIf { it.isNotEmpty() } ?: return null
    return SaasVerificationResult.Verified(
        sessionId = id,
        phoneNumber = phone,
        carrier = carrier?.takeIf { it.isNotEmpty() },
        proofToken = proof,
        creditsRemaining = creditsRemaining,
        simResults = simResults,
    )
}
