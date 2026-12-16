package com.phorify.sdk

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class SaasQuota(
    val tenantId: String,
    val tenantName: String,
    val creditsBalance: Double,
    val rateLimitRpm: Int,
    val totalVerified: Int,
)

sealed class SaasVerificationResult {
    data class Verified(
        val sessionId: String,
        val phoneNumber: String,
        val carrier: String?,
        val proofToken: String,
        val creditsRemaining: Double,
        val simResults: List<SimVerification>,
    ) : SaasVerificationResult()

    data class Failed(
        val errorCode: String,
        val message: String,
        val httpStatus: Int? = null,
        val simResults: List<SimVerification> = emptyList(),
    ) : SaasVerificationResult()
}

fun interface SaasVerificationCallback {
    fun onResult(result: SaasVerificationResult)
}

class PhorifySaasClient @JvmOverloads constructor(
    context: Context,
    mode: PhorifyMode,
    private val apiKey: String,
    private val simReader: PhorifySimReader = PhorifySimReader(context),
    

    private val integrityTokenProvider: IntegrityTokenProvider? = null,
) {
    private val normalizedBaseUrl = baseUrlOf(mode)

    
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    suspend fun getQuota(): Result<SaasQuota> = withContext(Dispatchers.IO) {
        runCatching {
            val (code, body) = httpJson("GET", "$normalizedBaseUrl${reveal("e5d28e5eb82812b959", 174, 12, 106, 200)}", apiKey)
            if (code !in 200..299) {
                error(body.optString(reveal("b626c080ca4074", 191, 41, 147, 253), "HTTP $code"))
            }
            SaasQuota(
                tenantId = body.getString(reveal("c040fb5bbac36be99e", 208, 70, 188, 50)),
                tenantName = body.getString(reveal("f165a20e8be632bbad19f5", 225, 99, 229, 103)),
                creditsBalance = body.getDouble(reveal("f5ae4eed6514fa6a87e960dab3ff1f", 242, 128, 14, 156)),
                rateLimitRpm = body.getInt(reveal("159164bc5c0dc5077df8008942cc", 3, 157, 55, 209)),
                totalVerified = body.getInt(reveal("04b6035f6ce699c140fc5f2f35e4", 20, 186, 96, 6)),
            )
        }
    }

    

    suspend fun verifyDeviceNumber(
        externalRef: String? = null,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
    ): SaasVerificationResult = startAndComplete(externalRef, onProgress, expectedRaw = null)

    

    suspend fun verifyPhoneNumber(
        phoneNumber: String,
        externalRef: String? = null,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
    ): SaasVerificationResult = startAndComplete(externalRef, onProgress, expectedRaw = phoneNumber)

    
    fun verifyDeviceNumber(
        externalRef: String? = null,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
        callback: SaasVerificationCallback,
    ) {
        mainScope.launch { callback.onResult(verifyDeviceNumber(externalRef, onProgress)) }
    }

    
    fun verifyPhoneNumber(
        phoneNumber: String,
        externalRef: String? = null,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
        callback: SaasVerificationCallback,
    ) {
        mainScope.launch { callback.onResult(verifyPhoneNumber(phoneNumber, externalRef, onProgress)) }
    }

    

    suspend fun completeSession(
        sessionId: String,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
    ): SaasVerificationResult {
        
        
        val (getCode, getBody) = withContext(Dispatchers.IO) {
            val getUrl = "$normalizedBaseUrl${reveal("2295c99978427d6b8edcc6d883b7b5b4b6e0", 105, 75, 45, 15)}${URLEncoder.encode(sessionId, "UTF-8")}"
            httpJson("GET", getUrl, apiKey)
        }
        if (getCode !in 200..299) {
            return SaasVerificationResult.Failed(
                errorCode = getBody.optString(reveal("463182c021", 71, 17, 219, 165), "session_lookup_failed"),
                message = getBody.optString(reveal("b626c080ca4074", 191, 41, 147, 253), "HTTP $getCode"),
                httpStatus = getCode,
            )
        }
        val dialPlanJson = getBody.optJSONObject("dial_plan")
            ?: return SaasVerificationResult.Failed(
                errorCode = "dial_plan_unavailable",
                message = "Session setup incomplete. Update the backend or retry.",
                httpStatus = getCode,
            )
        val plan = DialPlan.fromJson(dialPlanJson)
        val nonce = getBody.optString("integrity_nonce").ifEmpty { null }
        return finishSession(sessionId, plan, nonce, onProgress, expectedPhone = null)
    }

    private suspend fun startAndComplete(
        externalRef: String?,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)?,
        expectedRaw: String?,
    ): SaasVerificationResult {
        val payload = JSONObject().apply {
            if (!externalRef.isNullOrBlank()) put(reveal("24fdd05c41a694f743b88a07", 37, 215, 137, 59), externalRef)
        }
        val (startCode, startBody) = withContext(Dispatchers.IO) {
            httpJson("POST", "$normalizedBaseUrl${reveal("7d2a56e627fde214d16359a7dc082acbe9", 54, 244, 178, 112)}", apiKey, payload)
        }
        if (startCode !in 200..299) {
            return SaasVerificationResult.Failed(
                errorCode = startBody.optString(reveal("463182c021", 71, 17, 219, 165), "start_failed"),
                message = startBody.optString(reveal("b626c080ca4074", 191, 41, 147, 253), "HTTP $startCode"),
                httpStatus = startCode,
            )
        }

        val dialPlanJson = startBody.optJSONObject("dial_plan")
            ?: return SaasVerificationResult.Failed(
                errorCode = "dial_plan_unavailable",
                message = "Session setup incomplete. Update the backend or retry.",
                httpStatus = startCode,
            )
        val plan = DialPlan.fromJson(dialPlanJson)
        val nonce = startBody.optString("integrity_nonce").ifEmpty { null }
        
        val expectedPhone = if (expectedRaw != null) {
            PhoneNumberParser.extractMobile(expectedRaw, plan)
                ?: return SaasVerificationResult.Failed(
                    errorCode = "invalid_phone_number",
                    message = "Enter a valid Egyptian (01XXXXXXXXX) or Saudi (05XXXXXXXX) mobile number",
                )
        } else {
            null
        }

        return finishSession(startBody.getString(reveal("551c", 88, 46, 4, 218)), plan, nonce, onProgress, expectedPhone)
    }

    private suspend fun finishSession(
        sessionId: String,
        plan: DialPlan,
        integrityNonce: String?,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)?,
        expectedPhone: String?,
    ): SaasVerificationResult {
        
        val relay = "$normalizedBaseUrl${reveal("2295c99978427d6b8edcc6d883b7b5b4b6e0", 105, 75, 45, 15)}${URLEncoder.encode(sessionId, "UTF-8")}${reveal("31b2e2e1d1a5", 122, 104, 86, 68)}"

        val simResults = simReader.verifyAllSimsSuspend(plan, onProgress)
        val firstValid = simResults.firstOrNull {
            it.result is SimReadResult.Success && it.result.phoneNumber != null &&
                (expectedPhone == null || it.result.phoneNumber == expectedPhone)
        }
        
        val notOnDevice = expectedPhone != null && firstValid == null &&
            simResults.any { (it.result as? SimReadResult.Success)?.phoneNumber != null }

        val body = JSONObject().apply {
            if (firstValid != null) {
                val ok = firstValid.result as SimReadResult.Success
                put(reveal("9c9c061ee00280", 139, 133, 127, 121), true)
                put(reveal("88a5edc8eef05f6bd1e6a28f", 156, 162, 168, 174), ok.phoneNumber)
                put(reveal("aa829588c02c3f", 173, 191, 209, 227), firstValid.carrier?.name ?: "UNKNOWN")
                put(reveal("a8d0aa42cfb50bc4e89fdb01", 190, 220, 250, 24), ok.rawResponse)
            } else {
                put(reveal("9c9c061ee00280", 139, 133, 127, 121), false)
                
                val seen = simResults.firstOrNull { it.result is SimReadResult.Success && it.result.phoneNumber != null }
                (expectedPhone ?: (seen?.result as? SimReadResult.Success)?.phoneNumber)?.let { put(reveal("88a5edc8eef05f6bd1e6a28f", 156, 162, 168, 174), it) }
                seen?.let { put(reveal("aa829588c02c3f", 173, 191, 209, 227), it.carrier?.name ?: "UNKNOWN") }
                put(
                    reveal("ced97a28a9bbc9958a84", 207, 249, 35, 77),
                    when {
                        notOnDevice -> "PHONE_NOT_ON_DEVICE"
                        else -> simResults.mapNotNull { (it.result as? SimReadResult.Failure)?.error }
                            .firstOrNull()?.toString() ?: "NO_VALID_SIM_NUMBER"
                    },
                )
            }
        }

        
        
        if (integrityNonce != null) {
            val token = runCatching { integrityTokenProvider?.fetchToken(integrityNonce) }.getOrNull()
            if (!token.isNullOrBlank()) body.put("integrity_token", token)
        }

        fun verifiedFrom(resp: JSONObject) = verifiedFromSessionFields(
            status = resp.optString(reveal("f70e36fd8573", 224, 22, 76, 130)).ifEmpty { null },
            sessionId = resp.optString(reveal("551c", 88, 46, 4, 218)).ifEmpty { null },
            phoneNumber = resp.optString(reveal("88a5edc8eef05f6bd1e6a28f", 156, 162, 168, 174)).ifEmpty { null },
            carrier = resp.optString(reveal("aa829588c02c3f", 173, 191, 209, 227)).ifEmpty { null },
            proofToken = resp.optString(reveal("e52e0ada8b6d8c7aa67a41", 241, 51, 117, 183)).ifEmpty { null },
            creditsRemaining = resp.optDouble(reveal("057ede9d95c46a1a672d85df5112aecfa1", 2, 80, 158, 236), -1.0),
            simResults = simResults,
        )

        fun kindOf(code: Int, resp: JSONObject) = classifyRelayResponse(
            code,
            status = resp.optString(reveal("f70e36fd8573", 224, 22, 76, 130)).ifEmpty { null },
            error = resp.optString(reveal("463182c021", 71, 17, 219, 165)).ifEmpty { null },
        )

        suspend fun getSession(): Pair<Int, JSONObject> = withContext(Dispatchers.IO) {
            val getUrl =
                "$normalizedBaseUrl${reveal("2295c99978427d6b8edcc6d883b7b5b4b6e0", 105, 75, 45, 15)}${URLEncoder.encode(sessionId, "UTF-8")}"
            httpJson("GET", getUrl, apiKey)
        }

        fun failedFrom(code: Int, resp: JSONObject) = SaasVerificationResult.Failed(
            errorCode = resp.optString(reveal("463182c021", 71, 17, 219, 165), "relay_failed"),
            message = resp.optString(reveal("b626c080ca4074", 191, 41, 147, 253), "HTTP $code"),
            httpStatus = code.takeIf { it > 0 },
            simResults = simResults,
        )

        fun notVerifiedFail(code: Int) = SaasVerificationResult.Failed(
            errorCode = if (notOnDevice) "PHONE_NOT_ON_DEVICE" else "verification_failed",
            message = if (notOnDevice) {
                "This number is not on any SIM in this device"
            } else {
                "Could not verify a valid mobile SIM number on this device"
            },
            httpStatus = code.takeIf { it > 0 },
            simResults = simResults,
        )

        
        
        suspend fun reconcileAfterAmbiguous(): SaasVerificationResult {
            var getRes: Pair<Int, JSONObject> = 0 to JSONObject()
            for (waitMs in longArrayOf(800L, 1_500L, 2_500L)) {
                delay(waitMs)
                getRes = getSession()
                if (getRes.first != 0) break
            }
            val (_, getBody) = getRes
            verifiedFrom(getBody)?.let { return it }
            if (getBody.optString(reveal("f70e36fd8573", 224, 22, 76, 130)) != "pending") {
                return failedFrom(getRes.first, getBody)
            }
            val (code2, body2) = withContext(Dispatchers.IO) { httpJson("POST", relay, apiKey, payload = body) }
            return when (kindOf(code2, body2)) {
                RelayHttpKind.SUCCESS_VERIFIED -> verifiedFrom(body2) ?: notVerifiedFail(code2)
                RelayHttpKind.SUCCESS_NOT_VERIFIED -> notVerifiedFail(code2)
                RelayHttpKind.ALREADY_FINALIZED -> {
                    val (_, g) = getSession()
                    verifiedFrom(g) ?: failedFrom(code2, body2)
                }
                RelayHttpKind.CLEAR_CLIENT_ERROR -> failedFrom(code2, body2)
                RelayHttpKind.AMBIGUOUS -> {
                    val (_, g) = getSession()
                    verifiedFrom(g) ?: failedFrom(code2, body2)
                }
            }
        }

        val (relayCode, relayBody) = withContext(Dispatchers.IO) {
            httpJson("POST", relay, apiKey, payload = body)
        }

        return when (kindOf(relayCode, relayBody)) {
            RelayHttpKind.SUCCESS_VERIFIED -> verifiedFrom(relayBody) ?: notVerifiedFail(relayCode)
            RelayHttpKind.SUCCESS_NOT_VERIFIED -> notVerifiedFail(relayCode)
            RelayHttpKind.CLEAR_CLIENT_ERROR -> failedFrom(relayCode, relayBody)
            RelayHttpKind.ALREADY_FINALIZED -> {
                val (_, g) = getSession()
                verifiedFrom(g) ?: failedFrom(relayCode, relayBody)
            }
            RelayHttpKind.AMBIGUOUS -> reconcileAfterAmbiguous()
        }
    }

    private fun httpJson(
        method: String,
        url: String,
        apiKey: String?,
        payload: JSONObject? = null,
    ): Pair<Int, JSONObject> = try {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            if (apiKey != null) setRequestProperty(reveal("2f0773f82c08fac46a", 19, 109, 199, 33), apiKey)
            doInput = true
            if (payload != null) {
                doOutput = true
                OutputStreamWriter(outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            }
        }

        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            code to json
        } finally {
            conn.disconnect()
        }
    } catch (e: IOException) {
        
        0 to JSONObject().put(reveal("463182c021", 71, 17, 219, 165), "network_error").put(reveal("b626c080ca4074", 191, 41, 147, 253), e.message ?: "Network error")
    } catch (e: IllegalArgumentException) {
        
        0 to JSONObject().put(reveal("463182c021", 71, 17, 219, 165), "invalid_api_key").put(reveal("b626c080ca4074", 191, 41, 147, 253), e.message ?: "Invalid API key")
    }
}
