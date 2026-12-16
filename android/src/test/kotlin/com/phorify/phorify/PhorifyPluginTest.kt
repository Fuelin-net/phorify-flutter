package com.phorify.phorify

import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlin.test.Test
import org.mockito.Mockito

internal class PhorifyPluginTest {
  @Test
  fun onMethodCall_beforeAttach_returnsNoContext() {
    val plugin = PhorifyPlugin()
    val call = MethodCall("getQuota", mapOf("mode" to "development", "apiKey" to "k"))
    val mockResult: MethodChannel.Result = Mockito.mock(MethodChannel.Result::class.java)
    plugin.onMethodCall(call, mockResult)
    Mockito.verify(mockResult).error("no_context", "Plugin not attached", null)
  }
}
