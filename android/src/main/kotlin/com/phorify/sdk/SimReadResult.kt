package com.phorify.sdk

sealed class SimReadResult {
    data class Success(
        val rawResponse: String,
        val phoneNumber: String? = null,
    ) : SimReadResult()

    data class Failure(val error: SimReadError) : SimReadResult()
}

data class SimVerification(
    val slotIndex: Int,
    val carrier: Carrier?,
    val result: SimReadResult,
)

sealed class SimReadError {
    data class PermissionDenied(val permission: String) : SimReadError()
    data class InvalidCode(val code: String) : SimReadError()
    data object UnsupportedCarrier : SimReadError()
    data class ReadFailed(val failureCode: Int) : SimReadError()
    data object Timeout : SimReadError()
    data object NumberNotFound : SimReadError() 
    data class Unexpected(val cause: Throwable) : SimReadError()
}
