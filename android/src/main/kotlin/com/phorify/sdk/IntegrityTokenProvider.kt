package com.phorify.sdk

fun interface IntegrityTokenProvider {
    
    suspend fun fetchToken(nonce: String): String?
}
