package com.frigate.tv.ui.settings

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.frigate.tv.BuildConfig
import com.frigate.tv.R
import com.frigate.tv.data.repository.AuthRepository
import com.frigate.tv.data.repository.ServerRepository
import com.frigate.tv.security.CertificatePinner
import com.frigate.tv.security.SecureStorage
import com.frigate.tv.ui.theme.FrigateTVTheme
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import javax.inject.Inject

@AndroidEntryPoint
class SettingsActivity : FragmentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var serverRepository: ServerRepository

    @Inject
    lateinit var secureStorage: SecureStorage

    @Inject
    lateinit var certificatePinner: CertificatePinner

    private var pendingSave: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FrigateTVTheme {
                SettingsScreen(
                    serverRepository = serverRepository,
                    secureStorage = secureStorage,
                    certificatePinner = certificatePinner,
                    onSaveClicked = { saveAction -> requestSaveWithBiometric(saveAction) },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun requestSaveWithBiometric(saveAction: () -> Unit) {
        if (!isBiometricRequired()) {
            saveAction()
            return
        }

        pendingSave = saveAction
        val executor = ContextCompat.getMainExecutor(this)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                pendingSave?.invoke()
                pendingSave = null
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                AppLogger.w("Settings", "Biometric auth error: $errString")
                pendingSave = null
            }
        }
        val prompt = BiometricPrompt(this, executor, callback)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_auth))
            .setSubtitle(getString(R.string.settings_biometric))
            .setNegativeButtonText(getString(R.string.back))
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun isBiometricRequired(): Boolean {
        if (!secureStorage.getBoolean("use_biometric", false)) {
            return false
        }
        return BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }
}

@Composable
fun SettingsScreen(
    serverRepository: ServerRepository,
    secureStorage: SecureStorage,
    certificatePinner: CertificatePinner,
    onSaveClicked: (saveAction: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var serverUrl by remember { mutableStateOf(secureStorage.getString("server_url", "https://frigate.local:8971") ?: "") }
    var username by remember { mutableStateOf(secureStorage.getString("server_username", "") ?: "") }
    var password by remember { mutableStateOf(secureStorage.getString("server_password", "") ?: "") }
    var useBiometric by remember { mutableStateOf(secureStorage.getBoolean("use_biometric", false)) }
    var certPinningEnabled by remember { mutableStateOf(secureStorage.getBoolean("cert_pinning", true)) }
    var statusMessage by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    val disposables = remember { CompositeDisposable() }
    DisposableEffect(Unit) {
        onDispose { disposables.clear() }
    }

    // Resolve strings up front: the local helpers below run outside a
    // composable context (Rx callbacks, coroutines) so they cannot call
    // stringResource themselves.
    val msgTesting = stringResource(R.string.testing)
    val msgOnline = stringResource(R.string.online)
    val msgServerError = stringResource(R.string.error_server)
    val msgNetworkError = stringResource(R.string.error_network)
    val msgInvalidUrl = stringResource(R.string.login_error_invalid_url)
    val msgCertError = stringResource(R.string.error_certificate)
    val msgSaved = stringResource(R.string.settings_saved)

    fun testConnection() {
        isBusy = true
        statusMessage = msgTesting
        disposables.add(
            serverRepository.healthCheck()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { healthy ->
                        statusMessage = if (healthy) msgOnline else msgServerError
                        isBusy = false
                    },
                    { err ->
                        statusMessage = msgNetworkError
                        isBusy = false
                        AppLogger.e("Settings", "Connection test failed", err)
                    }
                )
        )
    }

    fun pinServerCertificate() {
        val url = try {
            URL(serverUrl)
        } catch (e: Exception) {
            null
        }
        if (url == null) {
            statusMessage = msgInvalidUrl
            return
        }
        isBusy = true
        statusMessage = msgTesting
        val host = url.host
        val port = if (url.port != -1) url.port else if (url.protocol == "https") 443 else 80
        CoroutineScope(Dispatchers.IO).launch {
            val pin = CertificatePinner.fetchPinFromHost(host, port)
            withContext(Dispatchers.Main) {
                if (pin != null) {
                    certificatePinner.addPin(host, pin)
                    statusMessage = "Pinned $host"
                } else {
                    statusMessage = msgCertError
                }
                isBusy = false
            }
        }
    }

    fun saveSettings() {
        secureStorage.putString("server_url", serverUrl)
        secureStorage.putString("server_username", username)
        secureStorage.putString("server_password", password)
        secureStorage.putBoolean("use_biometric", useBiometric)
        secureStorage.putBoolean("cert_pinning", certPinningEnabled)
        statusMessage = msgSaved
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 96.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Server Connection Section
            SettingsSection(
                title = stringResource(R.string.server_connection),
                icon = Icons.Default.Wifi
            ) {
                SettingsRow(
                    label = stringResource(R.string.server_url),
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    keyboardType = KeyboardType.Uri
                )
                SettingsRow(
                    label = stringResource(R.string.username),
                    value = username,
                    onValueChange = { username = it }
                )
                SettingsRow(
                    label = stringResource(R.string.password),
                    value = password,
                    onValueChange = { password = it },
                    isPassword = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { testConnection() },
                        enabled = !isBusy
                    ) {
                        Text(stringResource(R.string.test_connection))
                    }
                    Text(
                        text = statusMessage,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(R.string.restart_hint),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Security Section
            SettingsSection(
                title = stringResource(R.string.security),
                icon = Icons.Default.Security
            ) {
                SwitchRow(
                    label = stringResource(R.string.biometric_auth),
                    checked = useBiometric,
                    onCheckedChange = { useBiometric = it }
                )
                SwitchRow(
                    label = stringResource(R.string.certificate_pinning),
                    checked = certPinningEnabled,
                    onCheckedChange = { certPinningEnabled = it }
                )
                Button(
                    onClick = { pinServerCertificate() },
                    enabled = !isBusy
                ) {
                    Text(stringResource(R.string.pin_server_certificate))
                }
            }

            // Camera Section
            SettingsSection(
                title = stringResource(R.string.cameras),
                icon = Icons.Default.Videocam
            ) {
                SettingsRow(
                    label = stringResource(R.string.default_camera),
                    value = secureStorage.getString("default_camera", "") ?: "",
                    onValueChange = { secureStorage.putString("default_camera", it) }
                )
                SwitchRow(
                    label = stringResource(R.string.prefer_hls),
                    checked = secureStorage.getBoolean("prefer_hls", true),
                    onCheckedChange = { secureStorage.putBoolean("prefer_hls", it) }
                )
            }

            // About Section
            SettingsSection(
                title = stringResource(R.string.about),
                icon = Icons.Default.Info
            ) {
                SettingsRow(
                    label = stringResource(R.string.app_version),
                    value = BuildConfig.VERSION_NAME,
                    enabled = false
                )
                SettingsRow(
                    label = stringResource(R.string.build_number),
                    value = BuildConfig.VERSION_CODE.toString(),
                    enabled = false
                )
            }

            // Save Button
            Button(
                onClick = { onSaveClicked { saveSettings() } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
            ) {
                Text(stringResource(R.string.save_settings))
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
    androidx.compose.material3.Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colors.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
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
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
            content()
        }
    }
}

@Composable
fun SettingsRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit = {},
    isPassword: Boolean = false,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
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
            visualTransformation = if (isPassword) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = keyboardType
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
            onCheckedChange = onCheckedChange
        )
    }
}