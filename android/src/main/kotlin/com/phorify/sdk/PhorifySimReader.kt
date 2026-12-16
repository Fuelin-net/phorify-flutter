package com.phorify.sdk

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

class PhorifySimReader(
    private val context: Context,
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
) {
    private val telephonyManager: TelephonyManager
        get() = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    private val mainHandler = Handler(Looper.getMainLooper())

    fun detectCarrier(): Carrier? {
        val tm = telephonyManager
        return Carrier.fromSim(tm.simOperator, tm.simOperatorName)
    }

    

    fun readSim(
        lookupCode: String,
        plan: DialPlan,
        parsePhoneNumber: Boolean = false,
        callback: (SimReadResult) -> Unit,
    ) = readSimOn(telephonyManager, lookupCode, plan, parsePhoneNumber, callback)

    @SuppressLint("MissingPermission")
    private fun readSimOn(
        tm: TelephonyManager,
        lookupCode: String,
        plan: DialPlan,
        parsePhoneNumber: Boolean,
        callback: (SimReadResult) -> Unit,
    ) {
        val code = lookupCode.trim()
        if (!isValidLookupCode(code, plan.lookupCodePattern)) {
            callback(SimReadResult.Failure(SimReadError.InvalidCode(lookupCode)))
            return
        }

        if (!hasPermission(Manifest.permission.CALL_PHONE)) {
            callback(SimReadResult.Failure(SimReadError.PermissionDenied(Manifest.permission.CALL_PHONE)))
            return
        }

        val completed = AtomicBoolean(false)
        val timeoutRunnable = Runnable {
            if (completed.compareAndSet(false, true)) {
                callback(SimReadResult.Failure(SimReadError.Timeout))
            }
        }
        mainHandler.postDelayed(timeoutRunnable, timeoutMs)

        val readCallback = object : TelephonyManager.UssdResponseCallback() {
            override fun onReceiveUssdResponse(
                telephonyManager: TelephonyManager,
                request: String,
                response: CharSequence,
            ) {
                mainHandler.removeCallbacks(timeoutRunnable)
                if (completed.compareAndSet(false, true)) {
                    val raw = response.toString()
                    val number = if (parsePhoneNumber) PhoneNumberParser.extractMobile(raw, plan) else null
                    callback(SimReadResult.Success(rawResponse = raw, phoneNumber = number))
                }
            }

            override fun onReceiveUssdResponseFailed(
                telephonyManager: TelephonyManager,
                request: String,
                failureCode: Int,
            ) {
                mainHandler.removeCallbacks(timeoutRunnable)
                if (completed.compareAndSet(false, true)) {
                    callback(SimReadResult.Failure(SimReadError.ReadFailed(failureCode)))
                }
            }
        }

        try {
            tm.sendUssdRequest(code, readCallback, mainHandler)
        } catch (t: Throwable) {
            mainHandler.removeCallbacks(timeoutRunnable)
            if (completed.compareAndSet(false, true)) {
                callback(SimReadResult.Failure(SimReadError.Unexpected(t)))
            }
        }
    }

    fun getSimNumber(
        plan: DialPlan,
        carrier: Carrier? = null,
        callback: (SimReadResult) -> Unit,
    ) {
        val resolved = carrier ?: detectCarrier()
        val code = resolved?.let { plan.dialCodeFor(it) }
        if (resolved == null || code == null) {
            callback(SimReadResult.Failure(SimReadError.UnsupportedCarrier))
            return
        }
        readSim(lookupCode = code, plan = plan, parsePhoneNumber = true, callback = callback)
    }

    

    @SuppressLint("MissingPermission")
    fun verifyAllSims(
        plan: DialPlan,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
        callback: (List<SimVerification>) -> Unit,
    ) {
        val subs = try {
            context.applicationContext.getSystemService(SubscriptionManager::class.java)
                .activeSubscriptionInfoList.orEmpty()
        } catch (e: SecurityException) {
            emptyList()
        }
        val results = mutableListOf<SimVerification>()

        fun verifySim(i: Int) {
            if (i >= subs.size) {
                callback(results)
                return
            }
            val slot = subs[i].simSlotIndex
            val tm = telephonyManager.createForSubscriptionId(subs[i].subscriptionId)
            val detected = Carrier.fromSim(tm.simOperator, tm.simOperatorName)
            val candidates = detected?.let { listOf(it) } ?: Carrier.forCountry(tm.simCountryIso)
            tryCarriers(tm, plan, candidates, 0, null, { onProgress?.invoke(slot, it) }) { carrier, result ->
                results += SimVerification(slot, carrier, result)
                verifySim(i + 1)
            }
        }
        verifySim(0)
    }

    private fun tryCarriers(
        tm: TelephonyManager,
        plan: DialPlan,
        carriers: List<Carrier>,
        index: Int,
        lastError: SimReadError?,
        onAttempt: (Carrier) -> Unit,
        done: (Carrier?, SimReadResult) -> Unit,
    ) {
        if (index >= carriers.size) {
            done(null, SimReadResult.Failure(lastError ?: SimReadError.UnsupportedCarrier))
            return
        }
        val carrier = carriers[index]
        val code = plan.dialCodeFor(carrier)
        if (code == null) {
            
            tryCarriers(tm, plan, carriers, index + 1, lastError, onAttempt, done)
            return
        }
        onAttempt(carrier)
        readSimOn(tm, code, plan, parsePhoneNumber = true) { result ->
            
            if (result is SimReadResult.Success && result.phoneNumber != null) {
                done(carrier, result)
            } else {
                val error = (result as? SimReadResult.Failure)?.error ?: SimReadError.NumberNotFound
                tryCarriers(tm, plan, carriers, index + 1, error, onAttempt, done)
            }
        }
    }

    suspend fun readSimSuspend(
        lookupCode: String,
        plan: DialPlan,
        parsePhoneNumber: Boolean = false,
    ): SimReadResult = suspendCancellableCoroutine { cont ->
        readSim(lookupCode, plan, parsePhoneNumber) { result ->
            if (cont.isActive) cont.resume(result)
        }
    }

    suspend fun getSimNumberSuspend(plan: DialPlan, carrier: Carrier? = null): SimReadResult =
        suspendCancellableCoroutine { cont ->
            getSimNumber(plan, carrier) { result ->
                if (cont.isActive) cont.resume(result)
            }
        }

    suspend fun verifyAllSimsSuspend(
        plan: DialPlan,
        onProgress: ((slotIndex: Int, carrier: Carrier) -> Unit)? = null,
    ): List<SimVerification> = suspendCancellableCoroutine { cont ->
        verifyAllSims(plan, onProgress) { results ->
            if (cont.isActive) cont.resume(results)
        }
    }

    private fun hasPermission(permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        const val DEFAULT_TIMEOUT_MS = 15_000L
    }
}

internal fun isValidLookupCode(code: String, pattern: String): Boolean =
    Regex(pattern).matches(code)
