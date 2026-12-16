# phorify_flutter

Flutter package for Phorify device verification on **Android only**.

## Platform support

| Platform | Status |
| --- | --- |
| **Android** | Supported |
| **iOS** | **Not supported yet** |

Do **not** call `PhorifyClient` on iOS. Every call throws `PhorifyException` with `code: unsupported_platform`.

## Install

```yaml
dependencies:
  phorify_flutter: ^0.2.0
```

```dart
import 'package:phorify_flutter/phorify_flutter.dart';
```

## Android usage

```dart
final client = PhorifyClient(
  mode: PhorifyMode.development,
  apiKey: 'fk_pub_YOUR_KEY',
);

final quota = await client.getQuota();
final result = await client.verifyDeviceNumber(externalRef: 'user-123');
```

Use only the publishable key (`fk_pub_…`) in the app.

### Modes

| Mode | Host | Use for |
| --- | --- | --- |
| `PhorifyMode.development` | `https://stg-api.phorify.com` | integrating and testing |
| `PhorifyMode.live` | `https://api.phorify.com` | real users |

The package picks the host from `mode`. Keys are environment-specific.

### Permissions

Request these at runtime **before** verify (also declared by the plugin):

- `CALL_PHONE`
- `READ_PHONE_STATE`
- `INTERNET`

## iOS — not supported yet

```dart
await client.verifyDeviceNumber();
```

Use Android, or wait for a future iOS release.

## Repository

https://github.com/Fuelin-net/phorify-flutter
