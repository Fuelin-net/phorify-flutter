package com.phorify.sdk

import android.content.Context
import android.util.Base64
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class PlayIntegrityTokenProvider(
    context: Context,
    private val cloudProjectNumber: Long,
) : IntegrityTokenProvider {
    private val appContext = context.applicationContext

    override suspend fun fetchToken(nonce: String): String? {
        if (cloudProjectNumber <= 0L) return null
        val requestNonce = Base64.encodeToString(
            nonce.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return suspendCancellableCoroutine { cont ->
            try {
                val manager = IntegrityManagerFactory.create(appContext)
                val request = IntegrityTokenRequest.builder()
                    .setCloudProjectNumber(cloudProjectNumber)
                    .setNonce(requestNonce)
                    .build()
                manager.requestIntegrityToken(request)
                    .addOnSuccessListener { resp -> if (cont.isActive) cont.resume(resp.token()) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            } catch (t: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
