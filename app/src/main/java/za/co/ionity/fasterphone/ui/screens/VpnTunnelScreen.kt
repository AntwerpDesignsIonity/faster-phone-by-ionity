package za.co.ionity.fasterphone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.data.VpnTunnelProtocol
import za.co.ionity.fasterphone.engine.VpnAndWireGuardEngine
import za.co.ionity.fasterphone.ui.FasterPhoneViewModel
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonityGlassCard
import za.co.ionity.fasterphone.ui.theme.IonityGradientButton
import za.co.ionity.fasterphone.ui.theme.IonityPill
import za.co.ionity.fasterphone.ui.theme.IonitySectionHeader

/**
 * Dedicated Ionity VPN Tab:
 * - Ionity Stealth Tunnel (Free Public Volunteer Relays — protocol compatibility disclosed in Terms & Licenses only)
 * - WireGuard Quantum-Fast Tunnel (Curve25519 keygen, wg0.conf editor/importer, endpoint probe)
 */
@Composable
fun VpnTunnelScreen(vm: FasterPhoneViewModel) {
    val shield by vm.shieldState.collectAsState()
    val protocol by vm.repo.vpnProtocol.collectAsState()
    val relays by vm.vpnRelays.collectAsState()
    val isLoadingRelays by vm.isLoadingRelays.collectAsState()
    val wgProfile by vm.repo.wireGuardProfile.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()

    var wgEndpoint by remember(wgProfile.endpoint) { mutableStateOf(wgProfile.endpoint) }
    var wgPeerPub by remember(wgProfile.peerPublicKey) { mutableStateOf(wgProfile.peerPublicKey) }
    var wgAddress by remember(wgProfile.addressCidr) { mutableStateOf(wgProfile.addressCidr) }
    var wgImportText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IonitySectionHeader(
                kicker = "04 · ENCRYPTED TUNNEL & WIREGUARD",
                title = "Ionity Tunnel & Free Relays",
                badge = if (shield.isVpnActive) "CONNECTED" else "DISCONNECTED"
            )
        }

        // Active Tunnel HUD Card
        item {
            IonityGlassCard(accentColor = if (shield.isVpnActive) IonityColors.Good else IonityColors.Orange) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.VpnLock,
                            contentDescription = null,
                            tint = if (shield.isVpnActive) IonityColors.Good else IonityColors.Orange,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (shield.isVpnActive) "TUNNEL ENCRYPTED & ACTIVE" else "TUNNEL READY",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (shield.isVpnActive) IonityColors.Good else IonityColors.Orange
                            )
                            Text(
                                text = "${protocol.label} · ${shield.connectedRelayLabel}",
                                fontSize = 11.sp,
                                color = IonityColors.Text
                            )
                            Text(
                                text = "DNS: ${shield.activeDns.primaryIp} (${if (shield.dohEnabled) "DoH/443" else "UDP/53"}) · ${shield.blockedQueriesCount} blackholed",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Cyan
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    VpnTunnelProtocol.entries.forEach { p ->
                        FilterChip(
                            selected = protocol == p,
                            onClick = { vm.selectVpnProtocol(p) },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    if (p == VpnTunnelProtocol.IONITY_STEALTH) "Stealth Free Relays" else "WireGuard Setup",
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IonityColors.Cyan.copy(alpha = 0.25f),
                                selectedLabelColor = IonityColors.Cyan
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                IonityGradientButton(
                    text = if (shield.isVpnActive) "DISCONNECT TUNNEL" else "CONNECT ${protocol.badge} TUNNEL",
                    onClick = { vm.toggleShieldVpn() },
                    modifier = Modifier.fillMaxWidth(),
                    brush = if (shield.isVpnActive) IonityColors.WarmGradient else IonityColors.PrimaryGradient
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(statusBanner, fontSize = 10.sp, color = IonityColors.Ice)
            }
        }

        if (protocol == VpnTunnelProtocol.IONITY_STEALTH) {
            // Free Public Volunteer Relay Directory (no OpenVPN brand name in UI)
            item {
                IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = IonityColors.Cyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Free Global Relay Servers (${relays.size})", style = MaterialTheme.typography.titleMedium)
                                Text("Live public community relays · Tap any server to arm tunnel", fontSize = 10.sp, color = IonityColors.Muted)
                            }
                        }
                        IconButton(onClick = { vm.refreshFreeVpnRelays() }, enabled = !isLoadingRelays) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh Relays", tint = IonityColors.Cyan)
                        }
                    }
                }
            }

            items(relays, key = { it.id }) { node ->
                IonityGlassCard(
                    accentColor = if (shield.connectedRelayLabel.contains(node.ip)) IonityColors.Good else IonityColors.LineStrong
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.connectToFreeRelay(node) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IonityPill(text = node.countryCode, color = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(node.countryName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text)
                            Text(
                                "${node.ip} · ${node.pingMs} ms · ${"%.1f".format(node.speedMbps)} Mbps · ${node.sessions} peers",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Muted
                            )
                        }
                        IonityPill(
                            text = if (shield.connectedRelayLabel.contains(node.ip) && shield.isVpnActive) "ACTIVE" else "CONNECT",
                            color = if (shield.connectedRelayLabel.contains(node.ip) && shield.isVpnActive) IonityColors.Good else IonityColors.Orange
                        )
                    }
                }
            }
        } else {
            // WireGuard Quantum-Fast Tunnel Setup & Keypair Lab
            item {
                IonityGlassCard(accentColor = IonityColors.Orange.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VpnKey, contentDescription = null, tint = IonityColors.Orange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("WireGuard Tunnel Configuration", style = MaterialTheme.typography.titleMedium)
                            Text("Curve25519 keygen, wg0.conf import & endpoint probe", fontSize = 11.sp, color = IonityColors.Muted)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { vm.generateNewWireGuardKeys() },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, IonityColors.Cyan),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generate Keys", fontSize = 11.sp, color = IonityColors.Cyan)
                        }
                        OutlinedButton(
                            onClick = {
                                val cfg = VpnAndWireGuardEngine.formatWireGuardConfig(wgProfile)
                                vm.copyToClipboard("Ionity WireGuard wg0.conf", cfg)
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, IonityColors.Orange),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Copy wg0.conf", fontSize = 11.sp, color = IonityColors.Orange)
                        }
                    }

                    if (wgProfile.publicKey.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("LOCAL PUBLIC KEY (SHARE WITH PEER):", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                        Text(
                            wgProfile.publicKey,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = IonityColors.Good
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wgEndpoint,
                        onValueChange = { wgEndpoint = it },
                        label = { Text("Peer Endpoint (host:51820)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = wgPeerPub,
                        onValueChange = { wgPeerPub = it },
                        label = { Text("Peer Server PublicKey (Base64)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = wgAddress,
                        onValueChange = { wgAddress = it },
                        label = { Text("Interface Address CIDR", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IonityGradientButton(
                            text = "SAVE & ARM WIREGUARD",
                            onClick = {
                                vm.saveAndConnectWireGuard(
                                    wgProfile.copy(
                                        endpoint = wgEndpoint.trim(),
                                        peerPublicKey = wgPeerPub.trim(),
                                        addressCidr = wgAddress.trim()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = wgImportText,
                        onValueChange = { wgImportText = it },
                        label = { Text("Or Paste Full wg0.conf Config Here", fontSize = 11.sp) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            if (wgImportText.isNotBlank()) {
                                vm.importWireGuardConf(wgImportText)
                                wgImportText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, IonityColors.Good),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = IonityColors.Good, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import wg0.conf Profile", fontSize = 11.sp, color = IonityColors.Good)
                    }
                }
            }
        }
    }
}
