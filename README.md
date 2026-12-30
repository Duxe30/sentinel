# Sentinel Lens

**Android 9+ · Version 4.0.3 beta · Java · Arabic and English**

Sentinel Lens combines a browser with an optional DNS filter for Android. You can use the browser on its own or enable device filtering for apps that use the system resolver.

تصفّح المواقع مع فلترة الإعلانات والنوافذ المنبثقة، أو فعّل فلترة DNS على الجهاز من لوحة التحكّم. تگدر تجرّب حجب النوافذ ومقارنة الصفحات محلياً بدون اتصال بالإنترنت.

[دليل الاستخدام](GUIDE.md) · [Build](#build) · [Tests](#tests) · [Copyright](COPYRIGHT.md)

## How filtering works

| Layer | What it does | Limits |
| --- | --- | --- |
| Browser | Checks hosts and URL paths, hides selected page elements and reviews new windows before displaying them. | WebView exposes only some redirects. Some login flows may need exceptions. |
| Device DNS | Uses Android VpnService to route DNS queries to a local resolver. Supports LIGHT, PRO and custom rules. | Uses the Android VPN slot. Apps with their own encrypted DNS can bypass this layer. |
| Page tools | Extracts links, saves text snapshots and compares a page with a previous copy. | Comparisons are manual. Avoid saving sensitive pages. |

The local VPN routes IPv4 UDP queries to a virtual DNS address. It does not decrypt HTTPS traffic. You can use the network resolver or opt in to Cloudflare DNS over HTTPS. The browser and DNS controls operate independently.

## Build

Open the project in Android Studio with JDK 17, Android SDK 35 and Build Tools 35.0.0. The Gradle debug variant uses a separate application ID ending in `.dev`. The application retains its existing Android package identifiers for compatibility.

For the standalone build, set `ANDROID_HOME` and run the following command from the repository root with Bash and zip available.

```bash
bash build.sh
```

The script creates a local signing key if one is missing and produces `Sentinel.apk`. Keep the key outside the repository. Updating an existing installation requires its original signing certificate.

## Tests

Run the Java checks with a JDK.

```bash
bash test.sh
```

For browser fixtures, install Python Playwright and Chromium, then run these commands from the repository root.

```bash
python3 tests/features.py
python3 tests/panel_test.py
python3 tests/power.py
python3 tests/fixture.py
python3 tests/popup_test.py
```

[Original test report](checks.txt) · [Build and device checklist](GUIDE.md#release-gate)

Test VPN permission changes, network handoff, battery use and native WebView behavior on a phone before relying on this beta. The repository contains the source and original build reports. It excludes APKs and private signing keys.

## Rights and attribution

**Copyright © 2026 duxe_1. All rights reserved.**

See [COPYRIGHT.md](COPYRIGHT.md) for the scope of this notice. HaGeZi’s bundled DNS lists retain their original attribution and [GPL-3.0 license](assets/COPYING.txt).
