package za.co.ionity.fasterphone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.engine.LegalAndLicensesRegistry
import za.co.ionity.fasterphone.ui.FasterPhoneViewModel
import za.co.ionity.fasterphone.ui.theme.IonityBackdrop
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonityGlassCard
import za.co.ionity.fasterphone.ui.theme.IonityGradientButton
import za.co.ionity.fasterphone.ui.theme.IonityPill
import za.co.ionity.fasterphone.ui.theme.IonitySegment

/**
 * First-Load Terms & Conditions Gate (saved permanently) +
 * Optional Firebase Free Auth 2.0 Login / Sign-Up OR 1-Tap Skip Login.
 */
@Composable
fun OnboardingGateScreen(vm: FasterPhoneViewModel) {
    val termsAccepted by vm.repo.termsAccepted.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()
    val firebaseKey by vm.repo.firebaseApiKey.collectAsState()

    var agreedChecked by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var apiKeyInput by remember(firebaseKey) { mutableStateOf(firebaseKey) }
    var showFirebaseKeyField by remember { mutableStateOf(false) }

    IonityBackdrop(segment = IonitySegment.BOOST) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Official Ionity Wordmark from www.ionity.co.za + App Emblem
            Image(
                painter = painterResource(id = R.drawable.ionity_wordmark_official),
                contentDescription = "Ionity Global",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(44.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ionity_faster_logo),
                    contentDescription = "Faster Phone by Ionity",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, IonityColors.Cyan, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "FASTER PHONE BY IONITY",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp),
                        color = IonityColors.Text
                    )
                    Text(
                        text = "v2.0.0 · WWW.IONITY.CO.ZA · POLICY 986 AED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = IonityColors.Cyan
                    )
                }
            }

            if (!termsAccepted) {
                // STEP 1: Mandatory First-Load Terms & Conditions Acceptance
                IonityGlassCard(accentColor = IonityColors.Cyan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("01 · TERMS & PRIVACY", style = MaterialTheme.typography.labelSmall, color = IonityColors.Cyan)
                        IonityPill(text = "REQUIRED ONCE", color = IonityColors.Orange)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Accept Terms & Conditions",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = IonityColors.Text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC07080D))
                            .border(1.dp, IonityColors.LineStrong, RoundedCornerShape(12.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = LegalAndLicensesRegistry.termsAndConditionsText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = IonityColors.Ice,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = agreedChecked,
                            onCheckedChange = { agreedChecked = it },
                            colors = CheckboxDefaults.colors(checkedColor = IonityColors.Cyan, checkmarkColor = IonityColors.Bg)
                        )
                        Text(
                            text = "I accept the Terms & Conditions, Free Relay Tunnel Disclosure, Privacy Notice (POPIA), and Policy 986 AED.",
                            fontSize = 11.sp,
                            color = IonityColors.Text
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    IonityGradientButton(
                        text = "ACCEPT & SAVE TERMS",
                        enabled = agreedChecked,
                        onClick = { vm.acceptTermsAndSave() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // STEP 2: Firebase Free Auth 2.0 Login OR Skip Login
                IonityGlassCard(accentColor = IonityColors.Blue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("02 · FIREBASE FREE AUTH 2.0", style = MaterialTheme.typography.labelSmall, color = IonityColors.Cyan)
                        IonityPill(text = "OPTIONAL", color = IonityColors.Good)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sign in with Ionity / Firebase Auth or Skip to run 100% Offline",
                        style = MaterialTheme.typography.titleMedium,
                        color = IonityColors.Text
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password (min 6 chars)", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showFirebaseKeyField) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = {
                                apiKeyInput = it
                                vm.repo.setFirebaseApiKey(it)
                            },
                            label = { Text("Firebase Spark Web API Key (Optional)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IonityGradientButton(
                            text = "SIGN IN",
                            onClick = { vm.signInWithFirebaseEmail(email, password, isSignUp = false) },
                            modifier = Modifier.weight(1f)
                        )
                        IonityGradientButton(
                            text = "REGISTER",
                            onClick = { vm.signInWithFirebaseEmail(email, password, isSignUp = true) },
                            modifier = Modifier.weight(1f),
                            brush = IonityColors.WarmGradient
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { vm.signInWithGoogleOAuth2(email) },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Continue with Google OAuth 2.0 (Firebase Free)", fontSize = 12.sp, color = IonityColors.Cyan, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { vm.skipLoginOffline() },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, IonityColors.Good),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Skip Login — Use 100% Local Offline Mode →", fontSize = 12.sp, color = IonityColors.Good, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { showFirebaseKeyField = !showFirebaseKeyField },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, IonityColors.LineStrong),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            if (showFirebaseKeyField) "Hide Firebase Spark API Key" else "Configure Custom Firebase Project Key",
                            fontSize = 11.sp,
                            color = IonityColors.Muted
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(statusBanner, fontSize = 11.sp, color = IonityColors.Ice)
                }
            }
        }
    }
}
