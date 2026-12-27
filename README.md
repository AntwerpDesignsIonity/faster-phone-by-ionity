# Faster Phone by Ionity (`v2.0.0`)

**Android Performance, Privacy, Encrypted DoH/Gravity, VPN & Security Suite — Android 6.0 through Android 16**

Engineered by **Ionity Global (Pty) Ltd** (Centurion, South Africa · CIPC `2026/276325/07` · [www.ionity.co.za](https://www.ionity.co.za) · [index.ionity.co.za](https://index.ionity.co.za)) using official Ionity wordmarks and the **Ionity Obsidian Glass** uniform-segment HUD (`#07080D` · `#0079E3` → `#00D2FF` · `#FF9500`).

---

## Highlights in v2.0.0

1. **Official Ionity Branding & Uniform Segment Backdrops**: Official `ionity.co.za` wordmark + bespoke app emblem + 5 tailored obsidian-glass blueprint-grid backdrops across **Boost**, **Clean**, **Shield**, **VPN**, and **Lab**.
2. **First-Load Terms & Conditions Gate + Firebase Free Auth 2.0 (or Skip Login)**: Persistent Terms & Privacy acceptance on first launch (with Free Relay protocol disclosure strictly in Terms & Deep Licenses), followed by optional Firebase Spark Free Auth 2.0 (Google OAuth 2.0 / Email) or 1-tap **Skip Login — 100% Local Offline Mode**.
3. **Google DNS `8.8.8.8` Carrier-Block Fix via Encrypted DoH (RFC 8484)**: Automatic HTTPS/443 DNS-over-HTTPS upstream resolution with failover across **Cloudflare `1.1.1.1`**, **Cloudflare Malware `1.1.1.2`**, **AdGuard Autonomous DNS `94.140.14.14`**, **Quad9 `9.9.9.9`**, and **Google DoH (`dns.google`)**, plus an on-device `<1 ms` DNS response cache and instant **Flush DNS**.
4. **Pi-hole Gravity Blackhole + AES-256-GCM Encrypted `cachdumptelemetry/` Vault**: Autonomous on-device ad, tracker, OEM telemetry, GNSS-SUPL, and spyware DNS blackholing that encrypts every quarantined hit with AES-256-GCM (fresh 96-bit IV) inside `cachdumptelemetry/`, with local decrypted preview and 1-tap secure shred.
5. **Dedicated VPN Tab (Free Public Relays + WireGuard Setup)**:
   - **Ionity Stealth Tunnel**: Live public volunteer free relay directory (country, ping, Mbps, sessions) with 1-tap tunnel connect & profile staging.
   - **WireGuard Quantum-Fast Tunnel**: RFC 7748 Curve25519 keypair generator, `wg0.conf` editor/importer/exporter, and endpoint latency probe.
6. **Real Wi-Fi RF Analyzer & Low-Latency Fine-Tuner**: Live SSID, RSSI dBm, 2.4/5/6 GHz channel & Wi-Fi 4/5/6/7 standard inspector, gateway ping, and official Android `WIFI_MODE_FULL_LOW_LATENCY` lock (disables 802.11 power-save doze jitter).
7. **30-Second Background RAM Guard + Permanent End-Task List**: Opt-in background foreground service (`30s / 1m / 5m / 15m`) that continuously reclaims RAM and permanently ends draining **non-official apps** marked by the user while protecting system and whitelisted apps.
8. **Malware & Spyware Interval Scanner**: Configurable `WorkManager` scans (`6h / 12h / 24h / Weekly`) + manual scan detecting stalkerware signatures, hidden-launcher apps, unknown sideloaded sources, and high-risk spyware permission clusters with 1-tap Network Cut / Uninstall.
9. **Top-App Battery Management & 1-Tap Emergency Panic Lockdown**: Live wattage (`W`), `mA`, remaining hours estimate, CPU MHz, 80% Charge Guard, Zero-Throttle Smart Power Saver, Home Screen 1-Tap Widget, Quick Settings Tiles, and 1-Tap Panic Lockdown.
10. **Deep Open-Source Licenses & Ionity Privilege Bridge**: Full in-app license attribution (OpenVPN GPL-2.0, WireGuard Apache-2.0/GPL-2.0, Pi-hole EUPL-1.2, AdGuard GPL-3.0/Apache-2.0, Shizuku & ADB Apache-2.0, VPN Gate, Firebase/AndroidX, and Ionity Policy 986 AED).

---

## Building Locally

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
