package com.deltaplax.nettools.ui.wifi

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

/**
 * Gates WiFi tooling behind the location permission required by Android to
 * expose SSID/BSSID/scan results. Shows content once granted.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LocationPermissionGate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val permission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)
    if (permission.status.isGranted) {
        content()
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                "Location access required",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                "Android requires location permission to read nearby WiFi SSIDs, " +
                    "BSSIDs and signal details. No location data leaves your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            Button(onClick = { permission.launchPermissionRequest() }) {
                Text("Grant permission")
            }
        }
    }
}

/** Maps an RSSI value to a human label. */
fun rssiQuality(rssi: Int): String = when {
    rssi >= -55 -> "Excellent"
    rssi >= -67 -> "Good"
    rssi >= -75 -> "Fair"
    rssi >= -85 -> "Weak"
    else -> "Very weak"
}
