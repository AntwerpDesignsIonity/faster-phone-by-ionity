# Faster Phone by Ionity

**Android Performance, Privacy, DNS & Storage Suite — Engineered for Android 6.0 through Android 16**

Built by **Ionity Global (Pty) Ltd** (Centurion, South Africa · [www.ionity.co.za](https://www.ionity.co.za) · [index.ionity.co.za](https://index.ionity.co.za)) in the signature **Ionity Obsidian Glass** visual language (`#07080D` · `#0079E3` → `#00D2FF` · `#FF9500`).

---

## Core Capabilities

- **Automated One Mainscreen Button (`BOOST ALL`)**: Orbital live Speed Score (0–100) core that runs the full 8-stage automated pipeline (DNS flush → Telemetry shield → RAM & process trim → Dormant Deep Sleep / Sleep → Cache & leftover purge → Storage TRIM → Zero-Throttle Power → Brand-New Flush) with real-time stage telemetry.
- **Google & Cloudflare DNS Optimizer + Flush DNS**: One-tap routing via local on-device `VpnService` to **Cloudflare `1.1.1.1` / `1.0.0.1`**, **Cloudflare Malware Shield `1.1.1.2`**, **Google Public DNS `8.8.8.8` / `8.8.4.4`**, or **Ionity Dual-Stack (`1.1.1.1` + `8.8.8.8`)**, with real-time DNS RTT latency benchmarking and Private DNS (DoT) shortcut.
- **Telemetry & Tracker Blocker**: Local RFC 1035 IPv4/UDP DNS sinkhole (`NXDOMAIN`) with 6 toggleable categories (Google/Android, OEM Bloat, Ads/Analytics, Social Trackers, Crash/Metrics, GNSS Assist), a **Block All Telemetry** switch, custom domain blocklist, and live blocked-domain feed.
- **Total Network & GNSS Radio Shield**: One-switch `0.0.0.0/0` & `::/0` local VPN network blackout + GNSS/A-GPS (`SUPL`/`XTRA`) blocking + 1-tap hardware GPS/Location and Airplane Mode lockdown controls.
- **Real-Time Network Stats**: Live per-second download/upload speeds (`TrafficStats`), animated RX/TX sparkline canvas, Wi-Fi vs. Cellular totals, link bandwidth, DNS latency comparison, and top 7-day per-app usage (`NetworkStatsManager`).
- **RAM Cleaner, Unneeded Process Stopper & Dormant Deep Sleep**: Inspects `/proc/meminfo`, ZRAM/Swap, and `UsageStatsManager` dormancy; categorizes apps into **Active / Sleep / Deep Sleep / Protected**; cleanly bridges Android 6–13 (`killBackgroundProcesses`) and Android 14–16 (Accessibility Auto-Engine + Privileged `am force-stop` / `am set-standby-bucket`).
- **Cache Protector (Whitelist)**: Lock icon per app ensures critical offline caches (Maps, Music, Banking, Messaging) are never wiped by Boost, TRIM, or Residual cleanup.
- **SHA-256 Duplicate File Remover**: Zero-false-positive 2-pass scanner (exact byte size → full SHA-256 hash) that safely deletes duplicate copies while always preserving the original.
- **Residual / Leftover App File Cleaner & Storage TRIM**: Finds orphaned uninstalled app folders, leftover `.apk`/`.apks`/`.xapk` installers, `.tmp`/`.log`/`.bak` junk, and empty directories, plus `sm fstrim` / storage compaction.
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
