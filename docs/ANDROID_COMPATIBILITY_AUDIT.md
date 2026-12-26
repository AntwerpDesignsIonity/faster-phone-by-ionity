# Android 6.0 – Android 16 Compatibility & Engineering Audit

**Product:** Faster Phone by Ionity (`za.co.ionity.fasterphone`)  
**Company:** Ionity Global (Pty) Ltd · Centurion, South Africa · [www.ionity.co.za](https://www.ionity.co.za)  
**Brand & Asset Index:** [index.ionity.co.za](https://index.ionity.co.za) · Policy 986 AED  
**Target Range:** `minSdk 23` (Android 6.0 Marshmallow) → `compileSdk/targetSdk 35` (Android 15/16)

---

## 1. Real-World Platform Differences: Older vs. Newer Android

Many legacy "phone cleaner" apps either break silently or show fake animations on modern Android because Google progressively tightened process, storage, VPN, and radio sandboxing between Android 6 and Android 16. **Faster Phone by Ionity** is engineered around an honest **3-Tier Execution Architecture**:

1. **Tier 1 — Standard Zero-Root (Android 6–16):** Works immediately with zero PC/ADB/root (`VpnService` DNS + telemetry sinkhole + network blackout, `TrafficStats` / `NetworkStatsManager`, 2-pass SHA-256 duplicate remover, residual/junk cleaner, Cache Protector, Zero-Throttle Smart Power, Thermal/Battery Guard, EXIF/Clipboard scrubber, and Benchmarks).
2. **Tier 2 — Accessibility Auto-Engine (Android 6–16, No Root):** Optional `IonityAutomationAccessibilityService` that automates System Settings → Clear Cache and Force Stop for non-protected apps while strictly skipping protected whitelists.
3. **Tier 3 — Privileged Shell / Wireless ADB / Shizuku / Root (Android 6–16):** Unlocks direct OS commands (`sm fstrim`, `pm trim-caches`, `am force-stop`, `am set-standby-bucket`, `private_dns_specifier`, `location_mode 0`, `dumpsys deviceidle force-idle`) — plus a built-in **1-Line ADB Power Pack** for instant copy/run from any PC or wireless ADB shell.

---

## 2. Feature-by-Feature Issue Matrix (Android 6–10 vs. Android 11–16)

| Capability | Older Android (6.0–10 / API 23–29) | Newer Android (11–16 / API 30–36) | How Faster Phone by Ionity Solves It |
|---|---|---|---|
| **DNS Optimizer & Flush** | No system Private DNS before Android 9 (API 28); ISP DNS causes high latency & tracking. | Android 9+ supports Private DNS (DoT), while Android 14+ enforces typed Foreground Services (`specialUse`) and restricts background FGS starts. | Uses a compliant `specialUse` local `IonityShieldVpnService` routing UDP/53 to Cloudflare (`1.1.1.1` / `1.1.1.2`), Google (`8.8.8.8`), or Dual-Stack, flushes via tunnel recycle + `ndc resolver flushdefaultif` (when privileged), plus Private DNS Settings shortcut. |
| **Telemetry & Tracker Blocker** | OEM bloatware (MIUI, Samsung DiagMon, Huawei HiCloud) & ad SDKs run aggressively in background. | Modern apps use encrypted HTTPS, so DNS-level sinkholing (`NXDOMAIN`) remains the cleanest zero-root block layer. | On-device IPv4/UDP DNS parser & `NXDOMAIN` sinkhole with 6 selectable categories, "Block All Telemetry" switch, and custom domain rules — 100% local. |
| **RAM & Background Processes** | `ActivityManager.killBackgroundProcesses()` works on third-party apps; low RAM (2–4 GB) causes severe launcher reloads. | **Android 14+ breaking change:** `killBackgroundProcesses()` can only kill the calling app's own processes. | Uses `killBackgroundProcesses()` on API 23–33; on API 34+ honestly switches to Tier-2 Accessibility Auto-Stopper or Tier-3 `am force-stop` without fake animations. |
| **Dormant Deep Sleep & Sleep** | Early Doze (Android 6+) still permits frequent wakeups by unused apps. | Android 9–16 uses App Standby Buckets (`active`, `working_set`, `frequent`, `rare`, `restricted`) with Android 16 enforcing active bucket quotas. | Uses `UsageStatsManager` to detect dormant apps (7–30+ days idle), manages Active/Sleep/Deep-Sleep/Protected lists, and applies `am set-standby-bucket restricted/rare` + Force Stop when privileged or via Accessibility. |
| **Cache Clean & Cache Protector** | `/Android/data` accessible via legacy storage permission; wiping everything breaks offline maps/music/auth caches. | Android 11–16 Scoped Storage isolates `/Android/data/<pkg>/cache`; Android 16 tightened automated cache clearing UI flows. | Enforces a persistent **Cache Protector whitelist** (lock icon per app) across One-Tap Boost, Residual Cleaner, TRIM, and Accessibility/ADB flows. |
| **Storage TRIM (`fstrim`)** | Older eMMC flash degrades rapidly as free space drops; manual TRIM yields huge responsiveness gains. | UFS/eMMC auto-TRIM runs only during idle overnight charging; manual `sm fstrim` requires ADB/Shizuku/Root. | Runs `sm fstrim` directly when privileged, compacts app caches & temp files in standard mode, and provides 1-tap copy for `adb shell sm fstrim`. |
| **Duplicate & Leftover Files** | `READ/WRITE_EXTERNAL_STORAGE` grants full scan; many apps leave orphan folders & `.apk` installers behind. | Android 11+ requires `MANAGE_EXTERNAL_STORAGE` (All Files Access) for cross-folder deduplication and residual scanning. | Guides user to All-Files Access on API 30+, runs a zero-false-positive **2-pass Size + SHA-256** duplicate scanner (preserving originals), and cross-checks `PackageManager` to find uninstalled app leftovers, leftover APKs, temp/log files, and empty folders. |
| **Block All Networks + GNSS** | Third-party apps cannot silently toggle Airplane Mode or GPS hardware without system/root privileges since Android 4.2+. | Android 10+ added Developer "Sensors Off" tile; GNSS hardware still cannot be disabled silently by non-system apps. | Engages a real local VPN `0.0.0.0/0` & `::/0` **Total Network Blackout**, blocks A-GPS / GNSS satellite-assist servers (`supl.google.com`, `izatcloud.net`, `glpals.com`), executes `settings put secure location_mode 0` when privileged, and surfaces 1-tap Location / Airplane Mode kill shortcuts. |
| **Power Saving Without Throttling** | Stock Battery Saver aggressively downclocks CPUs and drops animations/refresh rates, making older phones laggy. | Modern Battery Saver caps 120Hz to 60Hz and throttles big cores. | **Zero-Throttle Smart Power** cuts background auto-sync, telemetry radio wakeups, and dormant app churn while keeping foreground CPU/GPU clocks untouched. |
