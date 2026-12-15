package com.example.healthhub.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.healthhub.data.HealthConnectManager

@Composable
fun HealthConnectScreen() {
    val context = LocalContext.current
    val manager = remember { HealthConnectManager(context) }
    val scope = rememberCoroutineScope()
    var hasPermissions by remember { mutableStateOf(false) }
    var permissionsChecked by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Проверка разрешений...") }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = PermissionController
                .createRequestPermissionResultContract()
        ) { grantedPermissions ->
            hasPermissions = grantedPermissions.containsAll(manager.requiredPermissions)
            statusMessage = if (hasPermissions) {
                "Все разрешения предоставлены"
            } else {
                "Не все разрешения предоставлены"
            }
            permissionsChecked = true
        }

    LaunchedEffect(Unit) {
        if (manager.isAvailable()) {
            hasPermissions = manager.hasAllPermissions()
            statusMessage = if (hasPermissions) {
                "Все разрешения предоставлены"
            } else {
                "Необходимо предоставить разрешения"
            }
        } else if (manager.isUpdateRequired()) {
            statusMessage = "Необходимо установить или обновить Health Connect"
        } else {
            statusMessage = "Health Connect недоступен на устройстве"
        }
        permissionsChecked = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Health Hub",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (manager.isAvailable()) {
                "Health Connect доступен"
            } else {
                "Health Connect недоступен"
            },
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (manager.isAvailable() && !hasPermissions) {
            Button(
                onClick = {
                    try {
                        permissionLauncher.launch(manager.requiredPermissions)
                    } catch (e: Exception) {
                        println("$e")
                    } }
            ) {
                Text("Предоставить доступ")
            }
        }

        if (hasPermissions) {
            Text(text = "Приложение готово к работе с данными!")
        }
    }
}