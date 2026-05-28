package com.cipriantxt.carlockapp.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.cipriantxt.carlockapp.R
import com.cipriantxt.carlockapp.data.ble.ConnectionState
import com.cipriantxt.carlockapp.data.ble.LockState
import com.cipriantxt.carlockapp.util.rememberPermissionHandler

private val BLE_PERMISSIONS = arrayOf(
    Manifest.permission.BLUETOOTH_SCAN,
    Manifest.permission.BLUETOOTH_CONNECT
)

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val connectionState by viewModel.connectionState.collectAsState()
    val lockState by viewModel.lockState.collectAsState()
    val temperature by viewModel.temperature.collectAsState()
    val humidity by viewModel.humidity.collectAsState()
    val context = LocalContext.current

    val blePermissions = rememberPermissionHandler(
        permissions = BLE_PERMISSIONS,
        onPermissionsGranted = { viewModel.connect() }
    )

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional */ }

    var notifRequested by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (blePermissions.isGranted) {
            viewModel.autoConnect()
        }
    }

    LaunchedEffect(blePermissions.isGranted) {
        if (blePermissions.isGranted && !notifRequested &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
        ) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notifRequested = true
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        ConnectionCard(
            connectionState = connectionState,
            temperature = temperature,
            humidity = humidity,
            onConnect = {
                if (blePermissions.isGranted) {
                    viewModel.connect()
                } else {
                    blePermissions.requestPermissions()
                }
            },
            onDisconnect = { viewModel.disconnect() }
        )

        LockCard(
            lockState = lockState,
            enabled = connectionState == ConnectionState.BONDED ||
                      connectionState == ConnectionState.CONNECTED,
            onToggle = { viewModel.toggleLock() }
        )
    }
}

@Composable
private fun ConnectionCard(
    connectionState: ConnectionState,
    temperature: Float?,
    humidity: Float?,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 200.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 200.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (connectionState) {
                ConnectionState.DISCONNECTED -> {
                    Icon(
                        painter = painterResource(R.drawable.ic_bluetooth_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.bt_no_remote_connection),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onConnect) {
                        Text(stringResource(R.string.bt_connect_title))
                    }
                }

                ConnectionState.SCANNING, ConnectionState.CONNECTING -> {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.bt_connecting_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                ConnectionState.CONNECTED, ConnectionState.BONDED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SensorValue(
                            label = stringResource(R.string.sensor_temperature),
                            value = temperature?.let { "%.1f\u00B0C".format(it) } ?: "--"
                        )
                        SensorValue(
                            label = stringResource(R.string.sensor_humidity),
                            value = humidity?.let { "%.1f%%".format(it) } ?: "--"
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = onDisconnect) {
                        Text(stringResource(R.string.bt_disconnect_btn))
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorValue(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LockCard(
    lockState: LockState,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceVariant
            lockState == LockState.LOCKED -> MaterialTheme.colorScheme.primaryContainer
            lockState == LockState.UNLOCKED -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "lockCardColor"
    )

    Card(
        onClick = { if (enabled) onToggle() },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val iconRes = when (lockState) {
                LockState.LOCKED -> R.drawable.ic_locked_24dp
                LockState.UNLOCKED -> R.drawable.ic_unlocked_24dp
                LockState.UNKNOWN -> R.drawable.ic_question_mark_24dp
            }
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(96.dp)
            )
            Spacer(Modifier.height(12.dp))

            val title = when (lockState) {
                LockState.LOCKED -> R.string.locked_title
                LockState.UNLOCKED -> R.string.unlocked_title
                LockState.UNKNOWN -> R.string.unknown_lock_state_title
            }
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(4.dp))

            val desc = when (lockState) {
                LockState.LOCKED -> R.string.locked_desc
                LockState.UNLOCKED -> R.string.unlocked_desc
                LockState.UNKNOWN -> R.string.unknown_lock_state_desc
            }
            Text(
                text = stringResource(desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
