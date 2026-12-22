package com.frigate.tv.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import com.frigate.tv.data.repository.AuthRepository
import com.frigate.tv.data.repository.ServerRepository
import com.frigate.tv.di.HiltEntryPoints
import com.frigate.tv.security.CertificatePinner
import com.frigate.tv.security.SecureStorage
import com.frigate.tv.ui.theme.FrigateTVTheme
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.io.ByteArrayInputStream
import javax.inject.Inject
import javax.crypto.KeyGenerator

@AndroidEntryPoint
class SettingsActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var serverRepository: ServerRepository

    @Inject
    lateinit var secureStorage: SecureStorage

    @Inject
    lateinit var certificatePinner: CertificatePinner

    private val uiScope = CoroutineScope(Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FrigateTVTheme {
                SettingsScreen(
                    authRepository = authRepository,
                    serverRepository = serverRepository,
                    secureStorage = secureStorage,
                    certificatePinner = certificatePinner,
                    onBack = { finish() }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        uiScope.cancel()
    }
}

@Composable
fun SettingsScreen(
    authRepository: AuthRepository,
    serverRepository: ServerRepository,
    secureStorage: SecureStorage,
    certificatePinner: CertificatePinner,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val serverUrl by remember { mutableStateOf(secureStorage.getString("server_url", "https://frigate.local:8971")) }
    val username by remember { mutableStateOf(secureStorage.getString("server_username", "")) }
    val password by remember { mutableStateOf(secureStorage.getString("server_password", "")) }
    val useBiometric by remember { mutableStateOf(secureStorage.getBoolean("use_biometric", false)) }
    val certPinningEnabled by remember { mutableStateOf(secureStorage.getBoolean("cert_pinning", true)) }
    val isLoading by remember { mutableStateOf(false) }
    val connectionStatus by remember { mutableStateOf("Unknown") }

    val biometricPrompt = remember {
        BiometricPrompt(
            context as androidx.fragment.app.FragmentActivity,
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    // Biometric auth succeeded
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    AppLogger.w("Settings", "Biometric auth error: $errString")
                }
            }
        )
    }

    // Test connection
    fun testConnection() {
        isLoading = true
        connectionStatus = "Testing..."
        uiScope.launch {
            try {
                val result = serverRepository.healthCheck().blockingGet()
                connectionStatus = if (result) "Connected ✓" else "Failed ✗"
            } catch (e: Exception) {
                connectionStatus = "Error: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    // Save settings
    fun saveSettings() {
        uiScope.launch {
            secureStorage.putString("server_url", serverUrl)
            secureStorage.putString("server_username", username)
            secureStorage.putString("server_password", password)
            secureStorage.putBoolean("use_biometric", useBiometric)
            secureStorage.putBoolean("cert_pinning", certPinningEnabled)
            // Restart app to apply changes
            // In a real app, you'd recreate the OkHttpClient with new settings
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = { Text(stringResource(com.frigate.tv.R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )

            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .width(1200.dp)
                        .padding(48.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Server Connection Section
                    SettingsSection(
                        title = stringResource(com.frigate.tv.R.string.server_connection),
                        icon = Icons.Default.Wifi
                    ) {
                        SettingsRow(
                            label = stringResource(com.frigate.tv.R.string.server_url),
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            keyboardType = "url"
                        )
                        SettingsRow(
                            label = stringResource(com.frigate.tv.R.string.username),
                            value = username,
                            onValueChange = { username = it }
                        )
                        SettingsRow(
                            label = stringResource(com.frigate.tv.R.string.password),
                            value = password,
                            onValueChange = { password = it },
                            isPassword = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Button(
                                onClick = testConnection,
                                enabled = !isLoading
                            ) {
                                Text(if (isLoading) stringResource(com.frigate.tv.R.string.testing) else stringResource(com.frigate.tv.R.string.test_connection))
                            }
                            Text(
                                text = connectionStatus,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Security Section
                    SettingsSection(
                        title = stringResource(com.frigate.tv.R.string.security),
                        icon = Icons.Default.Security
                    ) {
                        SwitchRow(
                            label = stringResource(com.frigate.tv.R.string.biometric_auth),
                            checked = useBiometric,
                            onCheckedChange = { useBiometric = it }
                        )
                        SwitchRow(
                            label = stringResource(com.frigate.tv.R.string.certificate_pinning),
                            checked = certPinningEnabled,
                            onCheckedChange = { certPinningEnabled = it }
                        )
                        Button(onClick = { /* Manage certificates */ }) {
                            Text(stringResource(com.frigate.tv.R.string.manage_certificates))
                        }
                    }

                    // Camera Section
                    SettingsSection(
                        title = stringResource(com.frigate.tv.R.string.cameras),
                        icon = Icons.Default.Videocam
                    ) {
                        SettingsRow(
                            label = stringResource(com.frigate.tv.R.string.default_camera),
                            value = secureStorage.getString("default_camera", ""),
                            onValueChange = { secureStorage.putString("default_camera", it) }
                        )
                        SwitchRow(
                            label = stringResource(com.frigate.tv.R.string.auto_play_live),
                            checked = secureStorage.getBoolean("auto_play_live", true),
                            onCheckedChange = { secureStorage.putBoolean("auto_play_live", it) }
                        )
                        SwitchRow(
                            label = stringResource(com.frigate.tv.R.string.prefer_hls),
                            checked = secureStorage.getBoolean("prefer_hls", true),
                            onCheckedChange = { secureStorage.putBoolean("prefer_hls", it) }
                        )
                    }

                    // About Section
                    SettingsSection(
                        title = stringResource(com.frigate.tv.R.string.about),
                        icon = Icons.Default.Info
                    ) {
                        SettingsRow(
                            label = stringResource(com.frigate.tv.R.string.app_version),
                            value = BuildConfig.VERSION_NAME,
                            enabled = false
                        )
                        SettingsRow(
                            label = stringResource(com.frigate.tv.R.string.build_number),
                            value = BuildConfig.VERSION_CODE.toString(),
                            enabled = false
                        )
                        Button(onClick = { /* View licenses */ }) {
                            Text(stringResource(com.frigate.tv.R.string.open_source_licenses))
                        }
                    }

                    // Save Button
                    Button(
                        onClick = saveSettings,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                    ) {
                        Text(stringResource(com.frigate.tv.R.string.save_settings))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
            Divider()
            content()
        }
    }
}

@Composable
fun SettingsRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    keyboardType: String = "text"
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.width(500.dp),
            enabled = enabled,
            singleLine = true,
            visualTransformation = if (isPassword) androidx.compose.material3.PasswordVisualTransformation() else androidx.compose.material3.VisualTransformation.None,
            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(
                keyboardType = when (keyboardType) {
                    "url" -> androidx.compose.ui.text.input.KeyboardType.Uri
                    else -> androidx.compose.ui.text.input.KeyboardType.Text
                }
            )
        )
    }
}

@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = colors.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                thumbColor = colors.primary,
                trackColor = colors.primaryContainer
            )
        )
    }
}