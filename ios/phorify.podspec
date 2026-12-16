Pod::Spec.new do |s|
  s.name             = 'phorify_flutter'
  s.version          = '0.2.0'
  s.summary          = 'Phorify device verification for Flutter.'
  s.description      = <<-DESC
Phorify device verification for Flutter. Android supported; iOS not available yet.
                       DESC
  s.homepage         = 'https://phorify.com'
  s.license          = { :file => '../LICENSE' }
  s.author           = { 'Fuelin' => 'support@phorify.com' }
  s.source           = { :path => '.' }
  s.source_files = 'Classes/**/*'
  s.dependency 'Flutter'
  s.platform = :ios, '12.0'
  s.pod_target_xcconfig = { 'DEFINES_MODULE' => 'YES', 'EXCLUDED_ARCHS[sdk=iphonesimulator*]' => 'i386' }
  s.swift_version = '5.0'
end
