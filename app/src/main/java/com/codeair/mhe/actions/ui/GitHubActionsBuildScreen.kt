package com.codeair.mhe.actions.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.codeair.mhe.actions.GitHubActionsDispatchCoordinator
import com.codeair.mhe.actions.DispatchTarget

@Composable
fun GitHubActionsBuildScreen(
    coordinator: GitHubActionsDispatchCoordinator,
    onClose: () -> Unit,
    onBuildLocal: () -> Unit,
) {
    val state by coordinator.state.collectAsState()
    var selectedTarget by remember { mutableStateOf<DispatchTarget?>(null) }

    LaunchedEffect(Unit) {
        coordinator.checkAuthStatus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bản dựng",
                style = MaterialTheme.typography.headlineSmall
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Đóng")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Chọn nơi chạy bản dựng này. GitHub Actions hỗ trợ mọi hệ điều hành: Android, Linux, macOS, Windows, iOS.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Build cục bộ",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Chạy bản dựng trên thiết bị này bằng runtime cục bộ.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        selectedTarget = DispatchTarget.LOCAL
                        onBuildLocal()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Build ngay")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Build trên GitHub Actions",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Điều phối lên runner của GitHub Actions. Hỗ trợ build Android, Linux, macOS, Windows và iOS.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))

                when {
                    state.isCheckingAuth -> {
                        CircularProgressIndicator()
                    }
                    !state.isAuthenticated -> {
                        Text(
                            text = "Chưa kết nối GitHub. Hãy kết nối để điều phối bản dựng.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { coordinator.startDeviceFlowAuth() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kết nối GitHub")
                        }
                    }
                    else -> {
                        Text(
                            text = "Đã kết nối với ${state.authenticatedUser ?: "người dùng GitHub"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                selectedTarget = DispatchTarget.GITHUB_ACTIONS
                                coordinator.dispatchBuild()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isDispatching
                        ) {
                            if (state.isDispatching) {
                                CircularProgressIndicator()
                            } else {
                                Text("Điều phối")
                            }
                        }
                    }
                }

                state.dispatchResult?.let { result ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = result,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                state.runStatus?.let { status ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Trạng thái lần chạy: $status",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
