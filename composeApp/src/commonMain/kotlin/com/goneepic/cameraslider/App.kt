package com.goneepic.cameraslider

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview

import cameraslider.composeapp.generated.resources.Res
import cameraslider.composeapp.generated.resources.compose_multiplatform
import com.juul.kable.Advertisement
import com.juul.kable.Scanner
import com.juul.kable.Peripheral
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.catch

@Composable
@Preview
fun App() {
    MaterialTheme {
        var showContent by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val scanner = remember { 
            Scanner {
                // Try scanning for all devices without filters
            }
        }
        val advertisements = remember { mutableStateListOf<Advertisement>() }
        var isScanning by remember { mutableStateOf(false) }
        var scanJob by remember { mutableStateOf<Job?>(null) }
        var connectionStatus by remember { mutableStateOf<String?>(null) }
        var debugCount by remember { mutableStateOf(0) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = { showContent = !showContent }) {
                Text("Click me!")
            }
            Button(
                onClick = {
                    if (!isScanning) {
                        advertisements.clear()
                        connectionStatus = null
                        errorMessage = null
                        try {
                            scanJob = scanner
                                .advertisements
                                .onEach { ad ->
                                    debugCount++
                                    errorMessage = "Received advertisement: ${ad.name ?: "Unknown"}"
                                    // Basic de-duplication by name to keep list readable
                                    val exists = advertisements.any { it.name == ad.name }
                                    if (!exists) advertisements.add(ad)
                                }
                                .onStart { 
                                    errorMessage = "Scan started successfully"
                                }
                                .onCompletion { 
                                    errorMessage = "Scan completed"
                                }
                                .catch { e ->
                                    errorMessage = "Scan failed: ${e.message}"
                                }
                                .launchIn(scope)
                            isScanning = true
                        } catch (e: Exception) {
                            errorMessage = "Scan error: ${e.message}"
                        }
                    } else {
                        scanJob?.cancel()
                        isScanning = false
                    }
                }
            ) {
                Text(if (isScanning) "Stop Scan" else "Scan Bluetooth")
            }
            Text("Debug: Found $debugCount advertisements, ${advertisements.size} unique devices")
            if (isScanning) {
                Text("Scanning... (check logcat for errors)")
            }
            if (errorMessage != null) {
                Text("Error: $errorMessage", color = MaterialTheme.colorScheme.error)
            }
            AnimatedVisibility(showContent) {
                val greeting = remember { Greeting().greet() }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(painterResource(Res.drawable.compose_multiplatform), null)
                    Text("Compose: $greeting")
                }
            }
            if (connectionStatus != null) {
                Text(
                    text = connectionStatus ?: "",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            if (advertisements.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text("Discovered devices:")
                    advertisements.forEach { ad ->
                        val title = ad.name ?: "Unknown device"
                        Text(
                            text = title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    // Stop scanning before connecting
                                    scanJob?.cancel()
                                    isScanning = false
                                    scope.launch {
                                        try {
                                            val peripheral = Peripheral(ad)
                                            peripheral.connect()
                                            connectionStatus = "Connected to $title"
                                        } catch (t: Throwable) {
                                            connectionStatus = "Failed to connect: ${'$'}{t.message}"
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}