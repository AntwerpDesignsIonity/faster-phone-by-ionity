package za.co.ionity.fasterphone.engine

import za.co.ionity.fasterphone.data.LicenseEntry

/**
 * Ionity Global Legal Terms, Free Public Tunnel Disclosures, and Deep Open-Source Licenses.
 * Note: Per Ionity brand guidelines, third-party tunnel protocol names (e.g. OpenVPN protocol
 * compatibility) are disclosed strictly inside Terms & Conditions and Open-Source Licenses.
 */
object LegalAndLicensesRegistry {

    const val TERMS_VERSION = "FP-IONITY-LEGAL-2026.2 · Policy 986 AED"

    val termsAndConditionsText: String = """
        FASTER PHONE BY IONITY — TERMS & CONDITIONS, PRIVACY NOTICE & PROTOCOL DISCLOSURES
        Effective: December 2026 · Version: $TERMS_VERSION
        Publisher: Ionity Global (Pty) Ltd (CIPC Reg. 2026/276325/07), Centurion, South Africa
        Website: https://www.ionity.co.za · Brand & Asset Index: https://index.ionity.co.za

        1. ACCEPTANCE & LOCAL EXECUTION
        By tapping "Accept & Continue", you agree to these Terms and the Ionity Global Privacy Notice (POPIA Section 72 compliant). Your acceptance timestamp is saved locally on your device. Faster Phone by Ionity executes DNS filtering, RAM optimization, storage deduplication, malware scanning, and encrypted telemetry blackholing (cachdumptelemetry) 100% locally on your device.

        2. ENCRYPTED TUNNEL & FREE PUBLIC RELAY DISCLOSURE
        The built-in Ionity Stealth Tunnel connects via Android's VpnService API to free, community-operated volunteer relay servers (including the public academic VPN Gate relay directory maintained by the University of Tsukuba) using open-source OpenVPN-compatible TLS/UDP protocol profiles, as well as user-configured WireGuard tunnels. Free volunteer servers are operated by independent third parties with varying speeds, uptime, and logging policies; do not transmit highly sensitive banking credentials over unverified public volunteer relays.

        3. DNS RESOLVERS & GOOGLE DNS FALLBACK NOTICE
        Some mobile networks and ISPs intercept or block plaintext UDP/53 queries (notably causing Google Public DNS 8.8.8.8 lookups to fail). Faster Phone by Ionity automatically supports encrypted DNS-over-HTTPS (DoH RFC 8484 over port 443) for Cloudflare, AdGuard DNS, Quad9, and Google DNS with automatic failover.

        4. AUTONOMOUS FILTERING, PRIVILEGED BRIDGE & ENCRYPTED BLACKHOLE
        Telemetry, tracker, ad, and spyware domains matched by the autonomous Ionity Gravity Engine are blackholed locally and recorded inside the app-private encrypted `cachdumptelemetry/` vault using AES-256-GCM. Optional Accessibility Automation and Wireless ADB / Root bridge features run strictly under user authorization.

        5. OPTIONAL FIREBASE AUTHENTICATION (SPARK FREE TIER)
        Sign-in via Firebase Authentication (OAuth 2.0 / Email) is completely optional. You may skip login at any time and use all local features offline with zero account required.

        6. INTELLECTUAL PROPERTY & GOVERNING LAW
        Source code is licensed under MIT unless governed by third-party open-source licences listed in About & Licenses. Ionity, Ionity Global, AEDi, and Faster Phone by Ionity marks remain the property of Ionity Global (Pty) Ltd under Policy 986 AED. Governed by the laws of the Republic of South Africa.
    """.trimIndent()

    val deepOpenSourceLicenses: List<LicenseEntry> = listOf(
        LicenseEntry(
            name = "Ionity Global Brand & Policy 986 AED",
            spdx = "Proprietary Brand / MIT App Source",
            owner = "Ionity Global (Pty) Ltd (CIPC 2026/276325/07)",
            purpose = "Official wordmarks, orbital marks, Obsidian Glass design tokens (index.ionity.co.za).",
            referenceUrl = "https://index.ionity.co.za"
        ),
        LicenseEntry(
            name = "OpenVPN Protocol Specification & Community Client Standards",
            spdx = "GPL-2.0-only",
            owner = "OpenVPN Inc. & OpenVPN Community",
            purpose = "Disclosed protocol compatibility for Ionity Stealth Tunnel free public relay profiles (.ovpn).",
            referenceUrl = "https://openvpn.net/community-resources/licensing/"
        ),
        LicenseEntry(
            name = "WireGuard Protocol & Curve25519 Key Model",
            spdx = "Apache-2.0 / GPL-2.0",
            owner = "Jason A. Donenfeld / WireGuard Project",
            purpose = "High-speed Curve25519 / ChaCha20-Poly1305 WireGuard tunnel setup & configuration engine.",
            referenceUrl = "https://www.wireguard.com/"
        ),
        LicenseEntry(
            name = "VPN Gate Academic Experiment Relay Directory",
            spdx = "Public Academic Service",
            owner = "University of Tsukuba, Japan",
            purpose = "Live public directory of free volunteer encrypted tunnel relays.",
            referenceUrl = "https://www.vpngate.net/"
        ),
        LicenseEntry(
            name = "Pi-hole DNS Gravity Sinkhole Architecture",
            spdx = "EUPL-1.2",
            owner = "Pi-hole LLC & Contributors",
            purpose = "Architectural inspiration for local DNS gravity blackholing & encrypted telemetry quarantine.",
            referenceUrl = "https://pi-hole.net/"
        ),
        LicenseEntry(
            name = "AdGuard Autonomous Local Filtering Concepts & DNS",
            spdx = "GPL-3.0 / Apache-2.0",
            owner = "AdGuard Software Ltd",
            purpose = "Autonomous on-device ad/tracker DNS filtering & AdGuard DoH upstream resolver (94.140.14.14).",
            referenceUrl = "https://adguard.com/"
        ),
        LicenseEntry(
            name = "Shizuku & Android Debug Bridge (ADB) Execution Model",
            spdx = "Apache-2.0",
            owner = "RikkaApps / Android Open Source Project",
            purpose = "Inspiration for Ionity's built-in local Wireless Debugging & privileged shell bridge.",
            referenceUrl = "https://shizuku.rikka.app/"
        ),
        LicenseEntry(
            name = "Firebase Authentication & AndroidX Jetpack Compose",
            spdx = "Apache-2.0",
            owner = "Google LLC",
            purpose = "Optional Spark Free Tier OAuth 2.0 / Email authentication and Material 3 Compose UI.",
            referenceUrl = "https://firebase.google.com/"
        )
    )
}
