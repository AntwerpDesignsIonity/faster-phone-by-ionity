package za.co.ionity.fasterphone.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import za.co.ionity.fasterphone.ui.screens.CleanAndSleepScreen
import za.co.ionity.fasterphone.ui.screens.DiagnosticsAndExtrasScreen
import za.co.ionity.fasterphone.ui.screens.HomeBoostScreen
import za.co.ionity.fasterphone.ui.screens.NetworkAndShieldScreen
import za.co.ionity.fasterphone.ui.screens.OnboardingGateScreen
import za.co.ionity.fasterphone.ui.screens.VpnTunnelScreen
import za.co.ionity.fasterphone.ui.theme.IonityBackdrop
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonitySegment
import za.co.ionity.fasterphone.ui.theme.IonityTheme
import za.co.ionity.fasterphone.widget.IonityBoostWidgetProvider

class MainActivity : ComponentActivity() {

    private var autoBoostTriggerNonce = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        setContent {
            IonityTheme {
                FasterPhoneRoot(autoBoostNonce = autoBoostTriggerNonce.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(IonityBoostWidgetProvider.EXTRA_AUTO_BOOST, false) == true) {
            intent.removeExtra(IonityBoostWidgetProvider.EXTRA_AUTO_BOOST)
            autoBoostTriggerNonce.value += 1
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector, val segment: IonitySegment)

@Composable
private fun FasterPhoneRoot(
    autoBoostNonce: Int,
    vm: FasterPhoneViewModel = viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val termsAccepted by vm.repo.termsAccepted.collectAsState()
    val authSession by vm.repo.authSession.collectAsState()

    // First-load Terms Gate + Optional Firebase Auth / Skip Login Gate
    if (!termsAccepted || (!authSession.isSignedIn && !authSession.isSkippedGuest)) {
        OnboardingGateScreen(vm = vm)
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingVpn by vm.pendingVpnPermissionEvent.collectAsState()

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.onVpnPermissionGranted()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(autoBoostNonce) {
        if (autoBoostNonce > 0) {
            selectedTab = 0
            vm.runOneTapMasterBoost()
        }
    }

    LaunchedEffect(pendingVpn) {
        if (pendingVpn) {
            vm.consumeVpnPermissionEvent()
            val intent = VpnService.prepare(context)
            if (intent != null) {
                vpnLauncher.launch(intent)
            } else {
                vm.onVpnPermissionGranted()
            }
        }
    }

    val tabs = remember {
        listOf(
            NavTab("Boost", Icons.Default.Bolt, IonitySegment.BOOST),
            NavTab("Clean", Icons.Default.CleaningServices, IonitySegment.CLEAN),
            NavTab("Shield", Icons.Default.Security, IonitySegment.SHIELD),
            NavTab("VPN", Icons.Default.VpnLock, IonitySegment.VPN),
            NavTab("Lab", Icons.Default.Build, IonitySegment.DOCTOR)
        )
    }

    IonityBackdrop(segment = tabs[selectedTab].segment) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xEB0A0B12),
                    contentColor = IonityColors.Text,
                    modifier = Modifier.border(0.5.dp, IonityColors.LineStrong.copy(alpha = 0.35f))
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = IonityColors.Cyan,
                                selectedTextColor = IonityColors.Cyan,
                                unselectedIconColor = IonityColors.Faint,
                                unselectedTextColor = IonityColors.Faint,
                                indicatorColor = IonityColors.Blue.copy(alpha = 0.28f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .background(Color.Transparent)
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> HomeBoostScreen(
                        vm = vm,
                        onJumpToShield = { selectedTab = 2 },
                        onJumpToDoctor = { selectedTab = 4 }
                    )
                    1 -> CleanAndSleepScreen(vm = vm)
                    2 -> NetworkAndShieldScreen(vm = vm)
                    3 -> VpnTunnelScreen(vm = vm)
                    4 -> DiagnosticsAndExtrasScreen(vm = vm)
                }
            }
        }
    }
}
