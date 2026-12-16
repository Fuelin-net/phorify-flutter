import Flutter
import UIKit

public class PhorifyPlugin: NSObject, FlutterPlugin {
  public static func register(with registrar: FlutterPluginRegistrar) {
    let channel = FlutterMethodChannel(name: "com.phorify/sdk", binaryMessenger: registrar.messenger())
    let instance = PhorifyPlugin()
    registrar.addMethodCallDelegate(instance, channel: channel)
  }

  public func handle(_ call: FlutterMethodCall, result: @escaping FlutterResult) {
    result(
      FlutterError(
        code: "unsupported_platform",
        message: "Phorify is not available on this platform",
        details: nil
      )
    )
  }
}
