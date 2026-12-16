package com.phorify.phorify

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.phorify.sdk.PhorifyMode
import com.phorify.sdk.PhorifySaasClient
import com.phorify.sdk.PlayIntegrityTokenProvider
import com.phorify.sdk.SaasQuota
import com.phorify.sdk.SaasVerificationResult
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PhorifyPlugin : FlutterPlugin, MethodCallHandler {
  private lateinit var channel: MethodChannel
  private var appContext: Context? = null
  private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())

  private companion object {
    const val CLOUD_PROJECT_NUMBER = 0L
  }

  override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
    appContext = binding.applicationContext
    scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    channel = MethodChannel(binding.binaryMessenger, "com.phorify/sdk")
    channel.setMethodCallHandler(this)
  }

  override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
    channel.setMethodCallHandler(null)
    appContext = null
    scope.cancel()
  }

  override fun onMethodCall(call: MethodCall, result: Result) {
    val ctx = appContext
    if (ctx == null) {
      result.error("no_context", "Plugin not attached", null)
      return
    }

    val mode = call.argument<String>("mode")
        ?.let { raw -> PhorifyMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
    val apiKey = call.argument<String>("apiKey").orEmpty()
    if (mode == null) {
      result.error("invalid_mode", "mode must be development or live", null)
      return
    }
    when (call.method) {
      "getQuota" -> scope.launch(Dispatchers.IO) {
        val client = newClient(ctx, mode, apiKey)
        val quotaResult = client.getQuota()
        mainHandler.post {
          quotaResult.fold(
            onSuccess = { result.success(quotaMap(it)) },
            onFailure = { result.error("quota_failed", it.message, null) },
          )
        }
      }

      "verifyDeviceNumber" -> scope.launch(Dispatchers.IO) {
        val client = newClient(ctx, mode, apiKey)
        val externalRef = call.argument<String>("externalRef")
        val out = client.verifyDeviceNumber(externalRef)
        mainHandler.post { result.success(verificationMap(out)) }
      }

      "verifyPhoneNumber" -> scope.launch(Dispatchers.IO) {
        val client = newClient(ctx, mode, apiKey)
        val phone = call.argument<String>("phoneNumber").orEmpty()
        val out = client.verifyPhoneNumber(phone, call.argument<String>("externalRef"))
        mainHandler.post { result.success(verificationMap(out)) }
      }

      "completeSession" -> scope.launch(Dispatchers.IO) {
        val client = newClient(ctx, mode, apiKey)
        val sessionId = call.argument<String>("sessionId").orEmpty()
        val out = client.completeSession(sessionId)
        mainHandler.post { result.success(verificationMap(out)) }
      }

      else -> result.notImplemented()
    }
  }

  private fun newClient(ctx: Context, mode: PhorifyMode, apiKey: String): PhorifySaasClient {
    val integrity = if (CLOUD_PROJECT_NUMBER > 0L) PlayIntegrityTokenProvider(ctx, CLOUD_PROJECT_NUMBER) else null
    return PhorifySaasClient(ctx, mode, apiKey, integrityTokenProvider = integrity)
  }

  private fun quotaMap(q: SaasQuota): Map<String, Any?> = mapOf(
    "tenantId" to q.tenantId,
    "tenantName" to q.tenantName,
    "creditsBalance" to q.creditsBalance,
    "rateLimitRpm" to q.rateLimitRpm,
    "totalVerified" to q.totalVerified,
  )

  private fun verificationMap(r: SaasVerificationResult): Map<String, Any?> = when (r) {
    is SaasVerificationResult.Verified -> mapOf(
      "ok" to true,
      "sessionId" to r.sessionId,
      "phoneNumber" to r.phoneNumber,
      "carrier" to r.carrier,
      "proofToken" to r.proofToken,
      "creditsRemaining" to r.creditsRemaining,
    )
    is SaasVerificationResult.Failed -> mapOf(
      "ok" to false,
      "errorCode" to r.errorCode,
      "message" to r.message,
      "httpStatus" to r.httpStatus,
    )
  }
}
