# Faster Phone by Ionity

**Android Performance, Privacy, DNS & Storage Suite — Engineered for Android 6.0 through Android 16**

Built by **Ionity Global (Pty) Ltd** (Centurion, South Africa · [www.ionity.co.za](https://www.ionity.co.za) · [index.ionity.co.za](https://index.ionity.co.za)) in the signature **Ionity Obsidian Glass** visual language (`#07080D` · `#0079E3` → `#00D2FF` · `#FF9500`).

---

## Core Capabilities (`v1.1.0`)

- **Automated One Mainscreen Button (`BOOST ALL`) + Home Widget & Quick Settings Tiles**: Orbital live Speed Score (0–100) core with Grade (`A+`–`D`) and Before/After Delta telemetry bar, backed by a real **Android Home Screen 1-Tap Boost Widget** (`IonityBoostWidgetProvider`) and **Quick Settings Notification-Shade Tiles** (`Ionity Boost` & `Ionity Shield`, Android 7–16 compliant).
- **Authentic `www.ionity.co.za` Obsidian Glass HUD**: Ambient multi-radial blue/cyan/violet glows, blueprint coordinate grid, concentric orbital rings, specular top-edge glass cards, numbered Ionity section kickers (`01 ·`–`04 ·`), and neon gradient pill buttons.
- **Google & Cloudflare DNS Optimizer + On-Device DNS Response Cache + Flush DNS**: Local `VpnService` routing to **Cloudflare `1.1.1.1` / `1.0.0.1`**, **Cloudflare Malware Shield `1.1.1.2`**, **Google `8.8.8.8` / `8.8.4.4`**, or **Ionity Dual-Stack**, accelerated by an in-memory TTL DNS cache (`DnsResponseCache`) with instant Flush DNS clearing and live RTT ping.
- **Telemetry Blocker + Per-App Firewall + Total Network & GNSS Shield**: Local RFC 1035 IPv4/UDP DNS `NXDOMAIN` sinkhole (6 categories + Block All + custom domains), per-app network block toggle, `0.0.0.0/0` & `::/0` Total Blackout mode, and GNSS/SUPL/XTRA blocking + hardware GPS/Airplane shortcuts.
- **Real-Time Network Stats**: Live per-second download/upload speeds (`TrafficStats`), animated RX/TX sparkline canvas, Wi-Fi vs. Cellular totals, link bandwidth, DNS latency comparison, and top 7-day per-app usage (`NetworkStatsManager`).
- **RAM Cleaner, Unneeded Process Stopper, Dormant Deep Sleep & Interactive File Cleaners**: Inspects `/proc/meminfo`, ZRAM/Swap, and `UsageStatsManager` dormancy; categorizes apps into **Active / Sleep / Deep Sleep / Protected**; locks **Cache Protector** whitelists; and provides per-item & bulk cleanup for **SHA-256 Duplicates**, **Uninstalled App Leftovers**, **Large Files (>25 MB)**, and **Storage TRIM**.
- **Zero-Throttle Smart Power Saving**: Cuts background sync and radio wakeups without downclocking foreground CPU/GPU performance.
- **Flush All Things Brand New**: Safe deep refresh (DNS, temp/junk, unprotected caches, clipboard, background processes, TRIM) with zero personal data loss.
- **System Doctor & Auto-Repair**: Live health audit across RAM, Storage, Thermals, DNS/Shield, Dormant apps, and Junk with one-tap auto-repair.

## 9 Bonus Ionity Features Included

1. **Thermal Guard & CPU Cooldown Monitor** (`PowerManager.currentThermalStatus` + battery °C & voltage telemetry)
2. **Animation Scale Turbo** (`1.0x` / `0.5x` / `0.25x` / `0x` presets for 2× snappier UI on older & newer phones)
3. **Game & Focus Turbo Mode** (Priority DND + sync pause + low-latency `1.1.1.1` DNS lock)
4. **Storage Analyzer & Large File Hunter** (flags files > 25 MB instantly)
5. **Bloatware & Boot Auto-Start Auditor** (flags `BOOT_COMPLETED` receivers and known vendor bloatware)
6. **Smart Auto-Boost Scheduler** (`WorkManager` periodic maintenance & health checks)
7. **Battery Health & 80% Charge Guard** (customizable 70–95% longevity charge alert)
8. **Clipboard & Photo EXIF Metadata Privacy Scrubber** (wipes clipboard OTPs/passwords + strips GPS/device EXIF tags from JPEGs)
9. **Before/After Performance Micro-Benchmark** (measures real CPU ops/s, RAM bandwidth MB/s, Storage R/W MB/s, and DNS RTT with saved history)

---

## Building Locally

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

See [docs/ANDROID_COMPATIBILITY_AUDIT.md](docs/ANDROID_COMPATIBILITY_AUDIT.md) for the complete Android 6–16 engineering breakdown.

---

## Brand & Licence

- Source code: MIT License (see `LICENSE`).
- **Ionity**, **Ionity Global**, **AEDi**, and **Faster Phone by Ionity** brand marks and design assets sourced from [index.ionity.co.za](https://index.ionity.co.za) remain the property of **Ionity Global (Pty) Ltd** (CIPC `2026/276325/07`), governed by **Policy 986 AED**.
