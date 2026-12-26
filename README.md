# Шурик VPN

Android VPN client with a Russian interface. Application ID: `com.shurikvpn.app`.

## Version 0.2.0

- Adds official sing-box Android core dependency (libbox 1.14.11).
- Imports VLESS, VMess, Trojan, Shadowsocks and Hysteria2 share links.
- Imports sing-box JSON text/files.
- Accepts shared links from other Android apps and supported URI schemes.
- Stores imported profiles locally in app preferences.

## Current limitations

**The VPN tunnel is not active yet.** The current build prepares the core dependency and profile-import layer; the Android VpnService/libbox lifecycle, configuration conversion, connection statistics, automatic server testing and QR scanning still need implementation and device testing. The Connect button does not claim to establish a tunnel.

## Build

GitHub Actions workflow: **Android APK**. Download the `Shurik-VPN-debug` artifact after a successful run.

## Core and license

The embedded sing-box/libbox core is distributed under GPL-3.0-or-later. The application source is therefore being prepared for GPL-compatible distribution. Keep the upstream license and notices when redistributing builds.

- Core: https://github.com/SagerNet/sing-box
- Android libbox distribution: https://github.com/singbox-libbox/libbox-android
