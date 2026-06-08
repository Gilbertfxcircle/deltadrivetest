# Delta NetTools Pro

**Professional network diagnostics, WiFi analysis, scanning and troubleshooting toolkit for Android.**

Developed by **Delta Plax Technologies** · _Powered by Delta Plax Technologies_

A free, modern, Material 3 Android app aimed at network/telecom engineers, ISP operators,
sysadmins, cybersecurity professionals, IT support and networking students. It works offline
wherever possible and is monetised with **non‑intrusive** Google AdMob banners.

---

## Highlights

- **Kotlin + Jetpack Compose** with **Material 3** (Light Blue Professional theme + full Dark mode + optional Material You dynamic color).
- **MVVM** architecture, **Room** persistence, **Retrofit + Coroutines** networking.
- Fast startup, low memory, lifecycle‑aware ads — banners never interrupt the workflow.
- Minimum **Android 8.0 (API 26)**, targets **API 34**.

---

## Feature status

| Area | Tool | Status |
|------|------|--------|
| Dashboard | Local/Public IP, network type, SSID, signal, internet status, LAN device count, quick tools | ✅ Implemented |
| Terminal | `ping`, `traceroute`, `tracepath`, `nslookup`, `dig`, `host`, `rdns`, `whois`, `arp`, `netstat`, `route`, `telnet`, history, save, copy, export | ✅ Implemented |
| WiFi | Analyzer (channel congestion + best‑channel), Scanner (SSID/BSSID/security/freq), Signal Meter (live dBm graph) | ✅ Implemented |
| Scanning | Network Scanner (ping sweep + ARP/MAC + vendor), Port Scanner (TCP, fast/full/custom) | ✅ Implemented |
| Internet | Latency, jitter, packet‑loss, DNS response test | ✅ Implemented |
| DNS | Lookup (A/AAAA/CNAME/MX/NS/TXT) + reverse DNS over DoH | ✅ Implemented |
| IP | Public IP, geolocation, ASN, local IPv4/IPv6 | ✅ Implemented |
| Calculators | Subnet/CIDR, IPv4 info, IPv6 expand/compress, Bandwidth, Latency | ✅ Implemented |
| Reports | Export ping/scan/etc. history as **PDF / CSV / TXT** + share | ✅ Implemented |
| Settings | Theme (system/light/dark), dynamic color, about | ✅ Implemented |
| SSH Client | Interactive sessions, password/key auth, saved hosts, command exec, copy log | ✅ Implemented |
| Security Tools | TLS certificate inspection + HTTP security-header analysis with grading | ✅ Implemented |
| Monitoring | Live latency/packet-loss/signal graphs, download speed test, Room-backed history | ✅ Implemented |
| MikroTik | RouterOS-over-SSH: login profiles + one-tap commands (interfaces, DHCP, hotspot, PPPoE, ping…) | ✅ Implemented |

> All listed tools are functional. MikroTik connects to RouterOS via its SSH service and runs RouterOS CLI commands.

---

## Architecture

```
DeltaApp (Application)
  └── ServiceLocator (manual DI graph)
        ├── NetworkInfoProvider        (ConnectivityManager / WifiManager / TelephonyManager)
        ├── WifiScanner · LanScanner · PortScanner · TerminalEngine · InternetTestEngine
        ├── AppDatabase (Room)         → CommandHistoryDao, SavedHostDao
        ├── NetworkModule (Retrofit)   → IpInfoApi (ipwho.is), DohApi (Cloudflare DoH)
        ├── Repositories               → History, Host, IpInfo, Dns, Settings
        └── ReportExporter (PDF/CSV/TXT)

UI (Jetpack Compose, MVVM)
  MainActivity → DeltaNavHost
     ├── Bottom nav: Dashboard · Tools · Reports · Settings
     └── Tool screens (Terminal, WiFi*, Scanner*, DNS, IP, Calculators, Internet, …)
          each: Screen + ViewModel (StateFlow UiState) + viewModelFactory(ServiceLocator)
```

- **No heavyweight DI framework** — a single lazy `ServiceLocator` keeps the app light and startup fast.
- **Tool engines** live in `core/network` and `core/calc` and are pure/Android‑light so they're easy to test and reuse.
- **Results stream** as `Flow`s (ping, port scan, LAN sweep) for a responsive, cancellable UX.

### Project structure

```
DeltaNetToolsPro/
├── build.gradle.kts · settings.gradle.kts · gradle.properties
├── gradle/libs.versions.toml            # version catalog
├── gradlew · gradlew.bat · gradle/wrapper
└── app/
    ├── build.gradle.kts · proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml          # permissions + AdMob App ID
        ├── res/                         # strings, colors, themes (+night), icons, xml
        └── java/com/deltaplax/nettools/
            ├── DeltaApp.kt · MainActivity.kt
            ├── di/ServiceLocator.kt
            ├── core/
            │   ├── ads/                 # AdMobConfig, AdManager, BannerAd, RewardedAdHelper
            │   ├── calc/                # SubnetCalculator, BandwidthCalculator, Ipv6Util
            │   ├── model/               # IpInfo, NetworkStatus, Wifi/Scan models
            │   ├── network/             # NetworkInfoProvider, TerminalEngine, WifiScanner,
            │   │                        #   PortScanner, LanScanner, InternetTestEngine, OuiLookup
            │   └── report/              # ReportExporter (PDF/CSV/TXT)
            ├── data/
            │   ├── db/                  # Room: AppDatabase, daos, entities
            │   ├── remote/              # Retrofit: NetworkModule, api/, model/
            │   └── repository/          # History, Host, IpInfo, Dns, Settings
            └── ui/
                ├── theme/ · components/ · navigation/
                ├── dashboard/ · tools/ · terminal/ · wifi/ · scanner/
                ├── dns/ · ip/ · internet/ · calculators/
                ├── reports/ · settings/
                └── ssh/ · security/ · monitoring/ · mikrotik/   (scaffolded)
```

---

## AdMob integration

Implemented per Delta Plax requirements, with a strict **non‑intrusive** policy.

- **App ID** (in `AndroidManifest.xml` via a manifest placeholder): `ca-app-pub-5160809355863864~2430757214`
- **Banner unit** (production): `ca-app-pub-5160809355863864/9068473282`
- The Mobile Ads SDK is **initialised off the main thread at startup** (`DeltaApp`).
- **Banner ads** are lifecycle‑aware adaptive banners shown only at the **bottom of Dashboard, Reports and Settings**.
- A **rewarded ad** is offered *optionally* for advanced PDF report export — and the feature still works even if no ad is available.
- **Debug builds always use Google's official test ad units** (`BuildConfig.USE_TEST_ADS = true`) so no real impressions are generated during development. Release builds use the production units.

> ⚠️ Before publishing, build a **release** variant so live ad units are used, and add your device as a test device while testing release ads.

---

## Tech stack

| Concern | Choice |
|---|---|
| Language | Kotlin 2.0.20 |
| UI | Jetpack Compose (BOM 2024.09.02) + Material 3 |
| Architecture | MVVM + StateFlow |
| Persistence | Room 2.6.1 |
| Networking | Retrofit 2.11 + OkHttp 4.12 + Moshi (codegen) + Coroutines |
| Ads | Google Play Services Ads 23.3 |
| Permissions | Accompanist Permissions |
| SSH | SSHJ (bundled for the upcoming SSH client) |
| Build | AGP 8.5.2, Gradle 8.9 |

---

## Building

> Requires **Android Studio** (Koala or newer) with the Android SDK (API 34) and JDK 17.

```bash
# from the project root
./gradlew :app:assembleDebug      # build a debug APK (test ads)
./gradlew :app:assembleRelease    # build a release APK/AAB (live ads)
```

Or open the project in Android Studio and Run ▶ on a device/emulator.

The Gradle wrapper is included (`./gradlew`). The first build downloads the Android Gradle Plugin and
dependencies, so an internet connection is needed for the initial sync.

### Permissions used

| Permission | Why |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | All networking / status |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` | WiFi info & scan trigger |
| `ACCESS_FINE/COARSE_LOCATION` | Required by Android to read WiFi SSID/BSSID & scan results |
| `NEARBY_WIFI_DEVICES` (API 33+) | WiFi scanning without location on Android 13+ |
| `READ_PHONE_STATE` | Mobile network type/operator |
| `AD_ID` | AdMob advertising ID |

Location data **never leaves the device** — it is only used so Android will return WiFi details.

---

## Security & privacy notes

- SSH/host **passwords are never stored in plaintext**. The `saved_hosts` table holds only
  connection metadata; secrets are intended to be persisted via the Android Keystore /
  EncryptedSharedPreferences when the SSH client is finalised.
- Diagnostics run locally; only IP/DNS lookups call out to public, key‑less HTTPS services
  (`ipwho.is`, Cloudflare DoH).
- Ads are rated **G** and limited to bottom banners + an optional rewarded export.

---

## Roadmap (future expansion)

The architecture is built so these can be added without structural changes:

- **MikroTik** native RouterOS API (binary protocol) in addition to the current SSH transport
- **Cisco / Huawei / Ubiquiti** vendor packs
- **SNMP** monitoring, **VPN** testing, **BGP** analysis
- **Fiber diagnostics**, **LTE/5G** monitoring
- Upload throughput + scheduled background monitoring with notifications
- Encrypted credential vault (Android Keystore) for saved SSH/RouterOS passwords

---

_© Delta Plax Technologies. Delta NetTools Pro._
