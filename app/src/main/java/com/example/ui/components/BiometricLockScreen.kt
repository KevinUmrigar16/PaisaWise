package com.example.ui.components

import android.app.Activity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.ui.theme.currentRolePalette
import com.example.ui.theme.ObsidianDark
import com.example.util.BiometricAuthManager
import com.example.util.BiometricAuthResult
import com.example.util.BiometricAvailability

import com.example.ui.theme.isAppInDarkTheme

/**
 * Modern touch-to-unlock full-screen biometric security guard.
 * Protects financial records and transactions with native BiometricPrompt API.
 */
@Composable
fun BiometricLockScreen(
    userName: String,
    onUnlockSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppInDarkTheme()

    var statusMessage by remember { mutableStateOf("Touch fingerprint sensor to unlock") }
    var isAuthenticating by remember { mutableStateOf(false) }
    var hasAuthError by remember { mutableStateOf(false) }

    fun triggerBiometricPrompt() {
        val activity = context as? FragmentActivity ?: return
        val availability = BiometricAuthManager.checkAvailability(context)

        if (availability == BiometricAvailability.NO_HARDWARE) {
            statusMessage = "No biometric hardware detected on device"
            hasAuthError = true
            return
        }

        isAuthenticating = true
        hasAuthError = false
        statusMessage = "Verifying identity..."

        try {
            BiometricAuthManager.authenticate(
                activity = activity,
                title = "Unlock PaisaWise",
                subtitle = "Touch sensor or confirm device credentials to access your financial vault"
            ) { result ->
                isAuthenticating = false
                when (result) {
                    is BiometricAuthResult.Success -> {
                        statusMessage = "Unlocked successfully"
                        hasAuthError = false
                        onUnlockSuccess()
                    }
                    is BiometricAuthResult.Failed -> {
                        statusMessage = "Biometric not recognized. Please try again."
                        hasAuthError = true
                    }
                    is BiometricAuthResult.Cancelled -> {
                        statusMessage = "Authentication cancelled. Tap sensor icon to retry."
                        hasAuthError = false
                    }
                    is BiometricAuthResult.Error -> {
                        statusMessage = result.errString.toString()
                        hasAuthError = true
                    }
                }
            }
        } catch (e: Exception) {
            isAuthenticating = false
            hasAuthError = true
            statusMessage = e.localizedMessage ?: "Biometric authentication unavailable on this device."
        }
    }

    // Automatically prompt biometrics when lock screen mounts
    LaunchedEffect(Unit) {
        triggerBiometricPrompt()
    }

    // Pulse animation for fingerprint target
    val infiniteTransition = rememberInfiniteTransition(label = "biometric_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val backgroundBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                ObsidianDark,
                Color(0xFF0F172A),
                Color(0xFF064E3B).copy(alpha = 0.25f),
                ObsidianDark
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF8FAFC),
                Color(0xFFF1F5F9),
                Color(0xFFD1FAE5).copy(alpha = 0.4f),
                Color(0xFFFFFFFF)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("biometric_lock_screen"),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            // Main Center Column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top App Branding & Security Badge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 20.dp)
                ) {
                    val rolePalette = currentRolePalette()
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, rolePalette.accentLight.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = rolePalette.accentLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ENCRYPTED FINANCIAL VAULT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = rolePalette.accentLight
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "PaisaWise",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val displayName = if (userName.isNotBlank() && userName != "User") userName else "there"
                    Text(
                        text = "Welcome back, $displayName",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Center Touch-to-Unlock Target with Animated Radial Glow
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(170.dp)
                    ) {
                        val lockAccent = currentRolePalette().accentLight
                        val lockPrimary = MaterialTheme.colorScheme.primary
                        // Outer animated pulse ring
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .scale(if (isAuthenticating) pulseScale else 1f)
                                .clip(CircleShape)
                                .background(lockAccent.copy(alpha = if (isAuthenticating) 0.15f else 0.08f))
                        )

                        // Intermediate glowing circle
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            lockPrimary.copy(alpha = 0.35f),
                                            lockAccent.copy(alpha = 0.1f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        // Central interactive fingerprint scanner target
                        Surface(
                            onClick = { triggerBiometricPrompt() },
                            shape = CircleShape,
                            color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 2.dp,
                                color = if (hasAuthError) MaterialTheme.colorScheme.error else lockAccent
                            ),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .size(88.dp)
                                .testTag("biometric_unlock_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Touch to Unlock",
                                    tint = if (hasAuthError) MaterialTheme.colorScheme.error else lockAccent,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Touch to Unlock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasAuthError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                // Bottom Action Options
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { triggerBiometricPrompt() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("biometric_primary_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Authenticate with Biometrics",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = { triggerBiometricPrompt() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Password,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Use Device PIN or Pattern",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
