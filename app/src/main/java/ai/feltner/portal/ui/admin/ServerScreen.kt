package ai.feltner.portal.ui.admin

import ai.feltner.portal.data.remote.UpdateServerSettingsRequest
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ServerScreen(viewModel: AdminViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadServer() }
    val settings = state.serverSettings

    AdminScaffold(
        title = "Server",
        onBack = onBack,
        busy = state.busy,
        error = state.error,
        onClearError = viewModel::clearError,
        notice = state.notice,
        onClearNotice = viewModel::clearNotice,
    ) {
        if (settings == null) return@AdminScaffold

        var publicUrl by remember(settings) { mutableStateOf(settings.publicUrl ?: "") }
        var proxies by remember(settings) { mutableStateOf(settings.trustedProxies.joinToString("\n")) }
        var cliPath by remember(settings) { mutableStateOf(settings.lmstudioCliPath ?: "") }
        var startAtLogin by remember(settings) { mutableStateOf(settings.startAtLogin) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            OutlinedTextField(
                value = publicUrl,
                onValueChange = { publicUrl = it },
                label = { Text("Public URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = proxies,
                onValueChange = { proxies = it },
                label = { Text("Trusted proxies — one IP per line") },
                modifier = Modifier.fillMaxWidth().height(110.dp).padding(top = 8.dp),
            )
            OutlinedTextField(
                value = cliPath,
                onValueChange = { cliPath = it },
                label = { Text("LM Studio CLI path (blank = auto-detect)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )

            if (settings.startupSupported) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) {
                    Text("Start at login", modifier = Modifier.weight(1f))
                    Switch(checked = startAtLogin, onCheckedChange = { startAtLogin = it })
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Data directory", style = MaterialTheme.typography.labelMedium)
            Text(settings.dataDir, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    viewModel.saveServer(
                        UpdateServerSettingsRequest(
                            publicUrl = publicUrl.ifBlank { null },
                            trustedProxies = proxies.lineSequence()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .toList(),
                            startAtLogin = if (settings.startupSupported) startAtLogin else null,
                            lmstudioCliPath = cliPath.trim(),
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save settings") }
        }
    }
}
