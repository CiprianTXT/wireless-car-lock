package com.cipriantxt.carlockapp.util

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.cipriantxt.carlockapp.R

private enum class DialogState { NONE, RATIONALE, PERMANENTLY_DENIED }

class PermissionState(
    val isGranted: Boolean,
    val requestPermissions: () -> Unit
)

@Composable
fun rememberPermissionHandler(
    permissions: Array<String>,
    onPermissionsGranted: () -> Unit,
    onPermissionsDenied: () -> Unit = {}
): PermissionState {
    val context = LocalContext.current
    val activity = context as? Activity

    var dialogState by remember { mutableStateOf(DialogState.NONE) }

    val allGranted = remember {
        permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }
    var granted by remember { mutableStateOf(allGranted) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            granted = true
            onPermissionsGranted()
        } else if (activity != null) {
            val permanentlyDenied = permissions.any { perm ->
                ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
            if (permanentlyDenied) {
                dialogState = DialogState.PERMANENTLY_DENIED
            } else {
                onPermissionsDenied()
            }
        }
    }

    val requestPermissions = {
        if (activity != null) {
            val currentlyGranted = permissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
            when {
                currentlyGranted -> {
                    granted = true
                    onPermissionsGranted()
                }
                permissions.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) } -> {
                    dialogState = DialogState.RATIONALE
                }
                else -> launcher.launch(permissions)
            }
        }
    }

    when (dialogState) {
        DialogState.RATIONALE -> {
            AlertDialog(
                onDismissRequest = {
                    dialogState = DialogState.NONE
                    onPermissionsDenied()
                },
                title = { Text(stringResource(R.string.bt_rationale_title)) },
                text = { Text(stringResource(R.string.bt_rationale_desc)) },
                confirmButton = {
                    TextButton(onClick = {
                        dialogState = DialogState.NONE
                        launcher.launch(permissions)
                    }) {
                        Text(stringResource(R.string.bt_rationale_ack))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        dialogState = DialogState.NONE
                        onPermissionsDenied()
                    }) {
                        Text(stringResource(R.string.bt_rationale_cancel))
                    }
                }
            )
        }

        DialogState.PERMANENTLY_DENIED -> {
            AlertDialog(
                onDismissRequest = {
                    dialogState = DialogState.NONE
                    onPermissionsDenied()
                },
                title = { Text(stringResource(R.string.bt_permission_denied_title)) },
                text = { Text(stringResource(R.string.bt_permission_denied_desc)) },
                confirmButton = {
                    TextButton(onClick = {
                        dialogState = DialogState.NONE
                        onPermissionsDenied()
                    }) {
                        Text(stringResource(R.string.bt_permission_denied_ack))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        dialogState = DialogState.NONE
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    }) {
                        Text(stringResource(R.string.bt_permission_denied_settings))
                    }
                }
            )
        }

        DialogState.NONE -> {}
    }

    return PermissionState(
        isGranted = granted,
        requestPermissions = requestPermissions
    )
}
