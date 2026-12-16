# phorify_example

Demonstrates how to use the phorify plugin.

## Build

The example needs a mode and a publishable key at build time:

```bash
flutter build apk \
  --dart-define=PHORIFY_MODE=development \
  --dart-define=PHORIFY_PUBLISHABLE_KEY=fk_pub_YOUR_KEY
```

`PHORIFY_MODE` is `development` (staging) or `live` (production). Use a key issued for that mode.

## Getting Started

This project is a starting point for a Flutter application.

A few resources to get you started if this is your first Flutter project:

- [Lab: Write your first Flutter app](https://docs.flutter.dev/get-started/codelab)
- [Cookbook: Useful Flutter samples](https://docs.flutter.dev/cookbook)

For help getting started with Flutter development, view the
[online documentation](https://docs.flutter.dev/), which offers tutorials,
samples, guidance on mobile development, and a full API reference.
