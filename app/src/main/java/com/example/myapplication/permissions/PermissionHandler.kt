package com.example.myapplication.permissions

import android.Manifest
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberCameraPermissionState(): PermissionState {
    val permissionState = rememberPermissionState(Manifest.permission.CAMERA)
    
    return remember(permissionState.status) {
        PermissionState(
            isGranted = permissionState.status.isGranted,
            shouldShowRationale = permissionState.status.shouldShowRationale,
            onRequestPermission = { permissionState.launchPermissionRequest() }
        )
    }
}

data class PermissionState(
    val isGranted: Boolean,
    val shouldShowRationale: Boolean,
    val onRequestPermission: () -> Unit
)

@Composable
fun PermissionRequired(
    permission: PermissionState,
    content: @Composable () -> Unit
) {
    when {
        permission.isGranted -> {
            content()
        }
        permission.shouldShowRationale -> {
            // Show rationale dialog
            PermissionRationaleDialog(
                onRequestPermission = permission.onRequestPermission
            )
        }
        else -> {
            // Show permission request
            PermissionRequestDialog(
                onRequestPermission = permission.onRequestPermission
            )
        }
    }
}

@Composable
fun PermissionRationaleDialog(
    onRequestPermission: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        title = {
            Text("Camera Permission Required")
        },
        text = {
            Text("This app needs camera access to detect wall cracks. Please grant permission to continue.")
        },
        confirmButton = {
            TextButton(onClick = onRequestPermission) {
                Text("Grant Permission")
            }
        }
    )
}

@Composable
fun PermissionRequestDialog(
    onRequestPermission: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        title = {
            Text("Camera Access Needed")
        },
        text = {
            Text("To detect wall cracks, this app needs access to your camera.")
        },
        confirmButton = {
            TextButton(onClick = onRequestPermission) {
                Text("Allow")
            }
        }
    )
}
